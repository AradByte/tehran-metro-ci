package com.ma.tehro.common

/**
 * True on the iOS and iPadOS builds. The shared UI follows Apple's design language
 * there (glass materials, continuous corners, native press feedback) while Android
 * keeps its Material styling, so the flag has to be available in common code.
 */
expect val isIosUi: Boolean
