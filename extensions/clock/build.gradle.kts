import com.android.build.api.dsl.ApplicationExtension

dependencies {
    testImplementation(libs.junit)
    // android.jar only has stubs of org.json, so unit tests need the real library.
    testImplementation(libs.json)
}

configure<ApplicationExtension> {
    defaultConfig {
        // The patched Clock needs Android 12L (API 32).
        minSdk = 32
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}
