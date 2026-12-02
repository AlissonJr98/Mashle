package com.mashle.app.di

import org.koin.core.module.Module

/**
 * Declaração expect do módulo de dependências específicas de cada sistema operacional
 * (driver do SQLite e armazenamento de preferências simples).
 */
expect fun platformModule(): Module
