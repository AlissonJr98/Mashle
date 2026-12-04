package com.mashle.app.widget

import com.mashle.app.domain.widget.WidgetSnapshot
import com.mashle.app.domain.widget.WidgetUpdater

class IosWidgetUpdater : WidgetUpdater {
    override fun update(snapshot: WidgetSnapshot) = Unit
    override fun clear() = Unit
}
