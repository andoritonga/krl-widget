# Keep only framework-instantiated components (AppWidgetProviders, Receivers, WorkManager Worker)
-keep class com.ando.krlwidget.widget.KrlScheduleWidgetProvider { *; }
-keep class com.ando.krlwidget.widget.KrlWidgetSmallProvider { *; }
-keep class com.ando.krlwidget.widget.KrlWidgetLargeProvider { *; }
-keep class com.ando.krlwidget.widget.WidgetActionReceiver { *; }
-keep class com.ando.krlwidget.ui.TrainReminderReceiver { *; }
-keep class com.ando.krlwidget.data.ScheduleSyncWorker { *; }
