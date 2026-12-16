package dev.senatorhaa.patches.clock.weather

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefBy
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.util.addMethod
import app.morphe.patcher.util.getReference
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Field
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

// The app's java.time comes from the desugared library, under j$.
private const val J_INSTANT = "Lj\$/time/Instant;"
private const val J_ZONE_ID = "Lj\$/time/ZoneId;"
private const val J_ZONE_OFFSET = "Lj\$/time/ZoneOffset;"
private const val J_ZONED_DATE_TIME = "Lj\$/time/ZonedDateTime;"

/** Clock classes and members the bridge uses, as smali references. Found from strings and types, never by R8 name. */
internal data class WeatherModel(
    val loaderClass: String,
    val daoField: String,
    val contextField: String,
    val citiesField: String,
    val previousSetField: String,
    val weatherByIdMethod: String,
    val cityClass: String,
    val cityIdField: String,
    val cityCoordinatesField: String,
    val latitudeField: String,
    val longitudeField: String,
    val weatherClass: String,
    val weatherConstructor: String,
    val listClass: String,
    val listFactory: String,
    val conditionClass: String,
    val temperatureClass: String,
    val setClass: String,
    val setConstructor: String,
    val immutableSetCopyOf: String,
    val featureStateClass: String,
)

private fun Field.smali() = "$definingClass->$name:$type"
private fun FieldReference.smali() = "$definingClass->$name:$type"
private fun Method.smali() = "$definingClass->$name(${parameterTypes.joinToString("")})$returnType"
private fun MethodReference.smali() = "$definingClass->$name(${parameterTypes.joinToString("")})$returnType"
private fun Method.parameterList() = parameterTypes.map { it.toString() }
private fun isStatic(flags: Int) = AccessFlags.STATIC.isSet(flags)

private fun requirePublic(classDef: ClassDef) {
    if (!AccessFlags.PUBLIC.isSet(classDef.accessFlags)) throw PatchException("${classDef.type} is not public")
}

private fun requireMethod(type: String, name: String, parameters: List<String>, returnType: String) {
    val found = classDefByOrNull(type)?.methods?.any {
        it.name == name && it.returnType == returnType && it.parameterList() == parameters
    } ?: false
    if (!found) throw PatchException("The app has no $type->$name(${parameters.joinToString("")})$returnType")
}

internal fun findWeatherModel(): WeatherModel {
    val weather = WeatherToStringFingerprint.originalClassDef
    val weatherInit = weather.methods.singleOrNull { it.name == "<init>" }
        ?: throw PatchException("Weather class ${weather.type} has no single constructor")
    val w = weatherInit.parameterList()
    if (w.size != 9 || w[0] != "Ljava/lang/String;" || w[4] != w[3] || w[5] != w[3] ||
        w[6] != J_ZONED_DATE_TIME || w[7] != J_ZONED_DATE_TIME || w[8] != J_INSTANT
    ) throw PatchException("Unexpected Weather constructor: $w")
    val listClass = w[1]
    val conditionClass = w[2]
    val temperatureClass = w[3]
    if (classDefBy(temperatureClass).methods.none { it.name == "<init>" && it.parameterList() == listOf("F", "I") }) {
        throw PatchException("No Temperature(float, int) constructor in $temperatureClass")
    }

    val set = WeatherSetToStringFingerprint.originalClassDef
    val setInit = set.methods.singleOrNull { it.name == "<init>" }
        ?: throw PatchException("WeatherSet class ${set.type} has no single constructor")
    val s = setInit.parameterList()
    if (s.size != 3 || s[0] != "I") throw PatchException("Unexpected WeatherSet constructor: $s")
    val immutableSetClass = s[1]
    val featureStateClass = s[2]

    val loader = WeatherLoaderFingerprint.originalClassDef
    fun loaderField(type: String) = loader.fields.singleOrNull { it.type == type && !isStatic(it.accessFlags) }
        ?: throw PatchException("No single $type field in the weather loader ${loader.type}")
    val dao = WeatherAppCheckFingerprint.originalClassDef
    val contextField = dao.fields.singleOrNull { it.type == "Landroid/content/Context;" && !isStatic(it.accessFlags) }
        ?: throw PatchException("No Context field in the weather DAO ${dao.type}")

    val immutableSetCopyOf = WeatherLoaderFingerprint.originalMethod.implementation!!.instructions
        .filter { it.opcode == Opcode.INVOKE_STATIC }
        .mapNotNull { it.getReference<MethodReference>() }
        .lastOrNull { it.returnType == immutableSetClass && it.parameterTypes.map { p -> p.toString() } == listOf("Ljava/util/Collection;") }
        ?: throw PatchException("No ImmutableSet.copyOf(Collection) call in the weather loader")

    val listCandidates = classDefBy(listClass).methods.filter {
        isStatic(it.accessFlags) && it.returnType == listClass && it.parameterList() == listOf("[Ljava/lang/Object;")
    }
    val listFactory = listCandidates.singleOrNull()
        ?: listCandidates.singleOrNull { AccessFlags.VARARGS.isSet(it.accessFlags) }
        ?: throw PatchException("No single ImmutableList(Object[]) factory in $listClass: ${listCandidates.map { it.name }}")

    val weatherById = set.methods.singleOrNull {
        !isStatic(it.accessFlags) && it.returnType == weather.type && it.parameterList() == listOf("Ljava/lang/String;")
    } ?: throw PatchException("No single weather-by-id method (String) in ${set.type}")

    val city = CityToStringFingerprint.originalClassDef
    val cityId = CityToStringFingerprint.originalMethod.implementation!!.instructions
        .filter { it.opcode == Opcode.IGET_OBJECT }
        .mapNotNull { it.getReference<FieldReference>() }
        .firstOrNull { it.definingClass == city.type && it.type == "Ljava/lang/String;" }
        ?: throw PatchException("City.toString reads no String field of ${city.type}")

    // The coordinates are the city's field whose class holds exactly two doubles.
    val (coordinatesField, coordinates) = city.fields.filter { !isStatic(it.accessFlags) }
        .mapNotNull { field -> classDefByOrNull(field.type)?.let { field to it } }
        .singleOrNull { (_, c) -> c.fields.filter { !isStatic(it.accessFlags) }.map { it.type } == listOf("D", "D") }
        ?: throw PatchException("No coordinates field in City ${city.type}")
    // The latitude is the field the (double, double) constructor stores from its first parameter.
    val coordinatesInit = coordinates.methods.singleOrNull { it.name == "<init>" && it.parameterList() == listOf("D", "D") }
        ?: throw PatchException("No (double, double) constructor in ${coordinates.type}")
    val initCode = coordinatesInit.implementation!!
    val firstParameterRegister = initCode.registerCount - 4
    val stores = initCode.instructions.filter { it.opcode == Opcode.IPUT_WIDE }
    val latitude = stores.singleOrNull { (it as TwoRegisterInstruction).registerA == firstParameterRegister }
        ?.getReference<FieldReference>()
        ?: throw PatchException("Cannot tell the latitude field of ${coordinates.type}")
    val longitude = stores.mapNotNull { it.getReference<FieldReference>() }.singleOrNull { it.name != latitude.name }
        ?: throw PatchException("Cannot tell the longitude field of ${coordinates.type}")

    listOf(loader, dao, city, coordinates, weather, set, classDefBy(listClass), classDefBy(conditionClass),
        classDefBy(temperatureClass), classDefBy(featureStateClass)).forEach(::requirePublic)

    return WeatherModel(
        loaderClass = loader.type,
        daoField = loaderField(dao.type).smali(),
        contextField = contextField.smali(),
        citiesField = loaderField(listClass).smali(),
        previousSetField = loaderField(set.type).smali(),
        weatherByIdMethod = weatherById.smali(),
        cityClass = city.type,
        cityIdField = cityId.smali(),
        cityCoordinatesField = coordinatesField.smali(),
        latitudeField = latitude.smali(),
        longitudeField = longitude.smali(),
        weatherClass = weather.type,
        weatherConstructor = weatherInit.smali(),
        listClass = listClass,
        listFactory = listFactory.smali(),
        conditionClass = conditionClass,
        temperatureClass = temperatureClass,
        setClass = set.type,
        setConstructor = setInit.smali(),
        immutableSetCopyOf = immutableSetCopyOf.smali(),
        featureStateClass = featureStateClass,
    )
}

/** Replaces every WeatherBridge stub with code for this Clock build. */
internal fun writeWeatherBridge(m: WeatherModel, openWeatherMapKey: String) {
    requireMethod(J_INSTANT, "ofEpochMilli", listOf("J"), J_INSTANT)
    requireMethod(J_INSTANT, "atZone", listOf(J_ZONE_ID), J_ZONED_DATE_TIME)
    requireMethod(J_ZONE_OFFSET, "ofTotalSeconds", listOf("I"), J_ZONE_OFFSET)

    val bodies = mapOf(
        // The key is checked by the caller to hold no quote or backslash, so it is safe in a smali string.
        "openWeatherMapKey" to """
            const-string v0, "$openWeatherMapKey"
            return-object v0
        """,
        "context" to """
            check-cast p0, ${m.loaderClass}
            iget-object v0, p0, ${m.daoField}
            iget-object v0, v0, ${m.contextField}
            return-object v0
        """,
        "previousSet" to """
            check-cast p0, ${m.loaderClass}
            iget-object v0, p0, ${m.previousSetField}
            return-object v0
        """,
        "previousWeather" to """
            check-cast p0, ${m.setClass}
            invoke-virtual {p0, p1}, ${m.weatherByIdMethod}
            move-result-object v0
            return-object v0
        """,
        "cities" to """
            check-cast p0, ${m.loaderClass}
            iget-object v0, p0, ${m.citiesField}
            return-object v0
        """,
        "cityId" to """
            check-cast p0, ${m.cityClass}
            iget-object v0, p0, ${m.cityIdField}
            return-object v0
        """,
        "cityCoordinates" to """
            check-cast p0, ${m.cityClass}
            iget-object v0, p0, ${m.cityCoordinatesField}
            if-nez v0, :found
            const/4 v1, 0x0
            return-object v1
            :found
            const/4 v1, 0x2
            new-array v1, v1, [D
            iget-wide v2, v0, ${m.latitudeField}
            const/4 v4, 0x0
            aput-wide v2, v1, v4
            iget-wide v2, v0, ${m.longitudeField}
            const/4 v4, 0x1
            aput-wide v2, v1, v4
            return-object v1
        """,
        "conditions" to """
            invoke-static {}, ${m.conditionClass}->values()[${m.conditionClass}
            move-result-object v0
            return-object v0
        """,
        "featureStates" to """
            invoke-static {}, ${m.featureStateClass}->values()[${m.featureStateClass}
            move-result-object v0
            return-object v0
        """,
        "temperature" to """
            new-instance v0, ${m.temperatureClass}
            invoke-direct {v0, p0, p1}, ${m.temperatureClass}-><init>(FI)V
            return-object v0
        """,
        "instant" to """
            invoke-static {p0, p1}, $J_INSTANT->ofEpochMilli(J)$J_INSTANT
            move-result-object v0
            return-object v0
        """,
        "zonedDateTime" to """
            invoke-static {p0, p1}, $J_INSTANT->ofEpochMilli(J)$J_INSTANT
            move-result-object v0
            invoke-static {p2}, $J_ZONE_OFFSET->ofTotalSeconds(I)$J_ZONE_OFFSET
            move-result-object v1
            invoke-virtual {v0, v1}, $J_INSTANT->atZone($J_ZONE_ID)$J_ZONED_DATE_TIME
            move-result-object v0
            return-object v0
        """,
        "immutableList" to """
            invoke-static {p0}, ${m.listFactory}
            move-result-object v0
            return-object v0
        """,
        // Locals v0 to v9 hold the constructor arguments, so the range call works for any register layout.
        "weather" to """
            new-instance v0, ${m.weatherClass}
            move-object/from16 v1, p0
            move-object/from16 v2, p1
            check-cast v2, ${m.listClass}
            move-object/from16 v3, p2
            check-cast v3, ${m.conditionClass}
            move-object/from16 v4, p3
            check-cast v4, ${m.temperatureClass}
            move-object/from16 v5, p4
            check-cast v5, ${m.temperatureClass}
            move-object/from16 v6, p5
            check-cast v6, ${m.temperatureClass}
            move-object/from16 v7, p6
            check-cast v7, $J_ZONED_DATE_TIME
            move-object/from16 v8, p7
            check-cast v8, $J_ZONED_DATE_TIME
            move-object/from16 v9, p8
            check-cast v9, $J_INSTANT
            invoke-direct/range {v0 .. v9}, ${m.weatherConstructor}
            return-object v0
        """,
        "weatherSet" to """
            invoke-static {p1}, ${m.immutableSetCopyOf}
            move-result-object v0
            check-cast p2, ${m.featureStateClass}
            new-instance v1, ${m.setClass}
            invoke-direct {v1, p0, v0, p2}, ${m.setConstructor}
            return-object v1
        """,
    )

    val bridge = mutableClassDefBy(BRIDGE)
    val stubs = bridge.methods.filter { it.name != "<init>" && it.name != "<clinit>" }
    if (stubs.map { it.name }.toSet() != bodies.keys) {
        throw PatchException("WeatherBridge has ${stubs.map { it.name }}, the patch writes ${bodies.keys}")
    }
    stubs.forEach { stub ->
        bridge.methods.remove(stub)
        bridge.addMethod(
            stub.name,
            listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
            stub.returnType,
            stub.parameterTypes.map { it.toString() },
            bodies.getValue(stub.name),
        )
    }
}
