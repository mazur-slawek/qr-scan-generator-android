package software.mazur.qrezzy.feature.generator

import android.content.Context
import software.mazur.qrezzy.composeapp.feature.generator.SharedGeneratorDependencies
import software.mazur.qrezzy.di.AndroidAppGraph
import software.mazur.qrezzy.feature.history.AndroidSharedErrorReporter
import software.mazur.qrezzy.feature.history.AndroidSharedFeedbackNotifier
import software.mazur.qrezzy.feature.history.AndroidSharedQrRenderer

fun createAndroidSharedGeneratorDependencies(appGraph: AndroidAppGraph, context: Context): SharedGeneratorDependencies =
    SharedGeneratorDependencies(
        createGeneratedQrUseCase = appGraph.createGeneratedQrUseCase,
        saveQrUseCase = appGraph.saveQrUseCase,
        observeAppSettingsUseCase = appGraph.observeAppSettingsUseCase,
        canSaveQrUseCase = appGraph.canSaveQrUseCase,
        getHistoryLimitStatusUseCase = appGraph.getHistoryLimitStatusUseCase,
        qrRenderer = AndroidSharedQrRenderer(
            qrBitmapGenerator = appGraph.qrBitmapGenerator,
            crashReporter = appGraph.crashReporter
        ),
        feedbackNotifier = AndroidSharedFeedbackNotifier(context = context.applicationContext),
        errorReporter = AndroidSharedErrorReporter(crashReporter = appGraph.crashReporter)
    )
