package com.mashle.app.export

import com.mashle.app.domain.export.ExportResult
import com.mashle.app.domain.export.ShareCardData
import com.mashle.app.domain.export.ShareCardExporter

class IosShareCardExporter : ShareCardExporter {
    override suspend fun shareAchievementCard(data: ShareCardData): ExportResult =
        ExportResult.Error("Compartilhamento de cartão iOS será conectado ao compilar no Xcode.")
}
