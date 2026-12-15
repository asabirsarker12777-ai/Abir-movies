package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory

class AbirMoviesApplication : Application(), ImageLoaderFactory {
    val appContainer: AppContainer by lazy { AppContainer(this) }

    override fun newImageLoader(): ImageLoader = appContainer.imageLoader
}
