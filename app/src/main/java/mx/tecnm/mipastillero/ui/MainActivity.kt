package mx.tecnm.mipastillero.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import mx.tecnm.mipastillero.R
import mx.tecnm.mipastillero.databinding.ActivityMainBinding
import mx.tecnm.mipastillero.ui.historial.HistorialFragment
import mx.tecnm.mipastillero.ui.hoy.HoyFragment
import mx.tecnm.mipastillero.ui.medicamentos.MedicamentosFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val pedirPermisoNotificaciones =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
            if (!concedido) avisarSinNotificaciones()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        binding.navegacion.setOnItemSelectedListener { item ->
            abrirSeccion(item.itemId)
            true
        }
        // tocar otra vez la sección actual no hace nada
        binding.navegacion.setOnItemReselectedListener { }

        if (savedInstanceState == null) {
            abrirSeccion(R.id.nav_hoy)
            revisarPermisoNotificaciones()
        }
    }

    private fun abrirSeccion(idMenu: Int) {
        val fragmento: Fragment = when (idMenu) {
            R.id.nav_medicamentos -> MedicamentosFragment()
            R.id.nav_historial -> HistorialFragment()
            else -> HoyFragment()
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.contenedor, fragmento)
            .commit()
    }

    /** En Android 13+ hay que pedir permiso para mostrar notificaciones. */
    private fun revisarPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        val permiso = Manifest.permission.POST_NOTIFICATIONS
        when {
            ContextCompat.checkSelfPermission(this, permiso) == PackageManager.PERMISSION_GRANTED -> Unit
            shouldShowRequestPermissionRationale(permiso) -> explicarPermiso(permiso)
            else -> pedirPermisoNotificaciones.launch(permiso)
        }
    }

    private fun explicarPermiso(permiso: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.permiso_titulo)
            .setMessage(R.string.permiso_mensaje)
            .setPositiveButton(R.string.permitir) { _, _ -> pedirPermisoNotificaciones.launch(permiso) }
            .setNegativeButton(R.string.ahora_no, null)
            .show()
    }

    private fun avisarSinNotificaciones() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.sin_permiso_titulo)
            .setMessage(R.string.sin_permiso_mensaje)
            .setPositiveButton(R.string.entendido, null)
            .show()
    }
}
