package com.example.back4app

import com.bumptech.glide.annotation.GlideModule
import com.bumptech.glide.module.AppGlideModule

// Esta clase de configuración soluciona la advertencia de Glide.
// No necesita contener nada dentro de las llaves.
@GlideModule
class MyAppGlideModule : AppGlideModule() {}
    
