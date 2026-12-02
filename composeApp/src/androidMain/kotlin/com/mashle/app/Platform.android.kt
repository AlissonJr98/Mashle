package com.mashle.app

import android.os.Build

/**
 * Implementação Android da função declarada em Platform.kt.
 */
actual fun getPlatformName(): String = "Android ${Build.VERSION.RELEASE}"
