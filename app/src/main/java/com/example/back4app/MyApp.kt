package com.example.back4app

import android.app.Application
import com.parse.Parse

class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()

        // Aquí se inicializa la conexión con Back4App
        Parse.initialize(
            Parse.Configuration.Builder(this)
                .applicationId("u2cfgKhQF9dQhm7UGvGlQwoGwZJEUvE0daWC40Ia")
                .clientKey("JDKNj3XhGqQifWtigce2qgC2uBlvZoHrW9SrGQz9")
                .server("https://parseapi.back4app.com/")
                .build()
        )
    }
}