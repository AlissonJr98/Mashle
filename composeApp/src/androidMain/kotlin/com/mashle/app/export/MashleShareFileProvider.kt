package com.mashle.app.export

import androidx.core.content.FileProvider

/**
 * FileProvider dedicado do Mashle para compartilhamento seguro de relatórios locais (CSV/PDF)
 * e cartões de conquista, isolado do FileProvider de updates de teste.
 */
class MashleShareFileProvider : FileProvider()
