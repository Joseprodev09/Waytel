package co.baq360.waytel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import co.baq360.waytel.ui.AppWaytel
import co.baq360.waytel.ui.RutasViewModel
import co.baq360.waytel.ui.TemaWaytel

class MainActivity : ComponentActivity() {
    private val vm: RutasViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TemaWaytel { AppWaytel(vm) }
        }
    }
}
