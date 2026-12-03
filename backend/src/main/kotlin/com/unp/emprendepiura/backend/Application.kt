package com.unp.emprendepiura.backend

import com.unp.emprendepiura.backend.core.config.AppConfig
import com.unp.emprendepiura.backend.core.plugins.configureHttpPlugins
import com.unp.emprendepiura.backend.core.plugins.configureRouting
import com.unp.emprendepiura.backend.core.plugins.configureSecurity
import com.unp.emprendepiura.backend.core.plugins.configureSerialization
import com.unp.emprendepiura.backend.core.plugins.configureStatusPages
import com.unp.emprendepiura.backend.di.AppContainer
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import io.ktor.server.netty.EngineMain

fun main(args: Array<String>) {
    EngineMain.main(args)
}

fun Application.module() {
    val appConfig = AppConfig.from(environment.config)
    val container = AppContainer(appConfig)

    monitor.subscribe(ApplicationStopped) {
        container.close()
    }

    configureSerialization()
    configureHttpPlugins()
    configureStatusPages()
    configureSecurity(container.jwtService)
    configureRouting(container)
}
