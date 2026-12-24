package com.floatingisland.app

import android.app.Application
import com.floatingisland.app.events.AppGraph

class FloatingIslandApp : Application() {

    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
        graph.start()
    }
}
