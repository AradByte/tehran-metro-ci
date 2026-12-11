package com.ma.tehro.di

import org.koin.mp.KoinPlatform

/**
 * Starts Koin once. Compose screens resolve ViewModels immediately, so this must be
 * called from the Swift entry point before the Compose UI is created.
 */
fun initKoinIos() {
    if (KoinPlatform.getKoinOrNull() == null) {
        initKoin()
    }
}
