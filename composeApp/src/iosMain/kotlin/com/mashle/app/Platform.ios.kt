package com.mashle.app

import platform.UIKit.UIDevice

/**
 * Implementação iOS pronta para quando o projeto for compilado em um Mac no futuro.
 */
actual fun getPlatformName(): String =
    "${UIDevice.currentDevice.systemName()} ${UIDevice.currentDevice.systemVersion}"
