package com.ma.tehro.di

import org.koin.mp.KoinPlatform

/**
 * Starts Koin once. Compose screens resolve ViewModels immediately, so this must be
 * called from the Swift entry point before the Compose UI is created.
 *
 * The `do` prefix is deliberate: Kotlin/Native renames exported functions that start
 * with `init` (to avoid Objective-C initializer semantics), so declaring this name
 * explicitly keeps the Swift call site stable.
 */
fun doInitKoinIos() {
    if (KoinPlatform.getKoinOrNull() == null) {
        initKoin()
    }
}
