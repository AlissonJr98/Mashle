package com.mashle.app.reminder

import com.mashle.app.domain.reminder.ReminderScheduler

class IosReminderScheduler : ReminderScheduler {
    override fun schedule(hour: Int, minute: Int, daysOfWeek: Set<Int>) = Unit
    override fun cancel() = Unit
}
