package com.example.s5_evaluacionpractica1paulinaiza

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

// ─────────────────────────────────────────────
// MODELO
// ─────────────────────────────────────────────
data class Producto(
    val id: Int,
    val nombre: String,
    val descripcion: String,
    val precio: Double,
    var stockActual: Int
)

// ─────────────────────────────────────────────
// VIEWMODEL
// ─────────────────────────────────────────────
class StockViewModel : ViewModel() {

    // Lista reactiva de productos precargados
    val productos = mutableStateListOf(
        Producto(1, "Tornillos M8",    "Tornillos de acero inoxidable M8x25", 0.15,  120),
        Producto(2, "Clavos 3 pulgadas","Clavos galvanizados de 3 pulgadas",   0.05,  3),
        Producto(3, "Pintura Blanca",  "Pintura latex interior 1 galón",       12.50, 8),
        Producto(4, "Brocha 4\"",      "Brocha de cerda natural 4 pulgadas",   3.75,  2),
        Producto(5, "Cinta Masking",   "Cinta adhesiva de papel 2cm x 50m",   1.20,  0),
        Producto(6, "Lija #80",        "Lija al agua grano 80 para madera",   0.80,  15),
        Producto(7, "Bisagras doradas","Par de bisagras doradas 3 pulgadas",   2.30,  4),
        Producto(8, "Cemento 50kg",    "Cemento gris resistencia 280 kg/cm2", 9.99,  22)
    )

    // Busca un producto por su id
    fun obtenerProducto(id: Int): Producto? {
        return productos.find { it.id == id }
    }

    // Actualiza el stock de un producto en la lista
    fun actualizarStock(id: Int, nuevaCantidad: Int) {
        val index = productos.indexOfFirst { it.id == id }
        if (index != -1) {
            productos[index] = productos[index].copy(stockActual = nuevaCantidad)
        }
    }

    // Calcula el valor total del inventario (AQUÍ en el ViewModel, NO en la UI)
    fun calcularValorTotalInventario(): Double {
        return productos.sumOf { it.precio * it.stockActual }
    }

    // Devuelve los productos con stock en cero
    fun obtenerProductosEnRiesgo(): List<Producto> {
        return productos.filter { it.stockActual < 5 }
    }

    // Cuenta los productos con stock = 0
    fun contarProductosSinStock(): Int {
        return productos.count { it.stockActual == 0 }
    }
}

// ─────────────────────────────────────────────
// ACTIVIDAD PRINCIPAL
// ─────────────────────────────────────────────
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val navController = rememberNavController()
                val viewModel: StockViewModel = viewModel()
                AppNavHost(navController = navController, viewModel = viewModel)
            }
        }
    }
}

// ─────────────────────────────────────────────
// NAVEGACIÓN
// ─────────────────────────────────────────────
@Composable
fun AppNavHost(navController: NavHostController, viewModel: StockViewModel) {
    NavHost(navController = navController, startDestination = "login") {

        // Pantalla 1
        composable("login") {
            PantallaLogin(navController)
        }

        // Pantalla 2 — recibe el nombre del operario
        composable(
            route = "catalogo/{nombre}",
            arguments = listOf(navArgument("nombre") { type = NavType.StringType })
        ) { backStackEntry ->
            val nombre = backStackEntry.arguments?.getString("nombre") ?: ""
            PantallaCatalogo(navController, viewModel, nombre)
        }

        // Pantalla 3 — recibe el id del producto
        composable(
            route = "editar/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            PantallaEdicion(navController, viewModel, id)
        }

        // Pantalla 4
        composable("reporte") {
            PantallaReporte(navController, viewModel)
        }
    }
}

// ─────────────────────────────────────────────
// PANTALLA 1: LOGIN
// ─────────────────────────────────────────────
@Composable
fun PantallaLogin(navController: NavHostController) {
    var nombre by remember { mutableStateOf("") }

    // El botón solo se habilita si tiene 3 o más caracteres
    val botonHabilitado = nombre.length >= 3

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Bienvenido a StockPro",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Tu nombre") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                navController.navigate("catalogo/$nombre")
            },
            enabled = botonHabilitado,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ingresar al Sistema")
        }
    }
}

// ─────────────────────────────────────────────
// PANTALLA 2: CATÁLOGO DE INVENTARIO
// ─────────────────────────────────────────────
@Composable
fun PantallaCatalogo(
    navController: NavHostController,
    viewModel: StockViewModel,
    nombre: String
) {
    // Filtro activo: "todos" o "critico"
    var filtro by remember { mutableStateOf("todos") }

    // Lista que se muestra según el filtro
    val listaFiltrada = if (filtro == "critico") {
        viewModel.productos.filter { it.stockActual < 5 }
    } else {
        viewModel.productos.toList()
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { navController.navigate("reporte") }) {
                Text("📊", fontSize = 20.sp)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Nombre del operario recibido de la Pantalla 1
            Text(
                text = "Operario: $nombre",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Botones de filtro
            Row(modifier = Modifier.padding(bottom = 12.dp)) {
                Button(
                    onClick = { filtro = "todos" },
                    modifier = Modifier.weight(1f).padding(end = 4.dp),
                    colors = if (filtro == "todos") ButtonDefaults.buttonColors()
                    else ButtonDefaults.buttonColors(containerColor = Color.LightGray)
                ) { Text("Ver Todo") }

                Button(
                    onClick = { filtro = "critico" },
                    modifier = Modifier.weight(1f).padding(start = 4.dp),
                    colors = if (filtro == "critico") ButtonDefaults.buttonColors(containerColor = Color.Red)
                    else ButtonDefaults.buttonColors(containerColor = Color.LightGray)
                ) { Text("Stock Crítico") }
            }

            // Lista de productos
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listaFiltrada) { producto ->
                    CardProducto(
                        producto = producto,
                        onClick = { navController.navigate("editar/${producto.id}") }
                    )
                }
            }
        }
    }
}

// Tarjeta individual de producto
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardProducto(producto: Producto, onClick: () -> Unit) {
    val colorStock = if (producto.stockActual < 5) Color.Red else Color.Unspecified

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = producto.nombre,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Text(text = "Precio: $${producto.precio}")
            Text(
                text = "Stock: ${producto.stockActual}",
                color = colorStock,
                fontWeight = if (producto.stockActual < 5) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

// ─────────────────────────────────────────────
// PANTALLA 3: EDICIÓN DE STOCK
// ─────────────────────────────────────────────
@Composable
fun PantallaEdicion(
    navController: NavHostController,
    viewModel: StockViewModel,
    id: Int
) {
    // Obtenemos el producto por id
    val producto = viewModel.obtenerProducto(id)

    if (producto == null) {
        // Si no se encuentra (raro, pero por si acaso)
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Producto no encontrado")
            Button(onClick = { navController.popBackStack() }) {
                Text("Volver")
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = producto.nombre,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = producto.descripcion,
            fontSize = 16.sp,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Stock actual",
            fontSize = 14.sp,
            color = Color.Gray
        )
        Text(
            text = "${producto.stockActual}",
            fontSize = 60.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Botones sumar y restar
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            // Restar — deshabilitado si stock es 0
            Button(
                onClick = {
                    viewModel.actualizarStock(id, producto.stockActual - 1)
                },
                enabled = producto.stockActual > 0,
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
            ) {
                Text("−  Restar", fontSize = 18.sp)
            }

            // Sumar
            Button(
                onClick = {
                    viewModel.actualizarStock(id, producto.stockActual + 1)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
            ) {
                Text("+  Sumar", fontSize = 18.sp)
            }
        }

        Spacer(modifier = Modifier.height(40.dp))

        // Guardar y volver
        Button(
            onClick = { navController.popBackStack() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar y Volver")
        }
    }
}

// ─────────────────────────────────────────────
// PANTALLA 4: REPORTE FINANCIERO
// ─────────────────────────────────────────────
@Composable
fun PantallaReporte(
    navController: NavHostController,
    viewModel: StockViewModel
) {
    // Los cálculos se hacen en el ViewModel, no aquí
    val valorTotal = viewModel.calcularValorTotalInventario()
    val sinStock   = viewModel.contarProductosSinStock()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Reporte Financiero",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        // Tarjeta de Capital Total
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1565C0))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Capital Invertido Total",
                    fontSize = 18.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$${"%.2f".format(valorTotal)}",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Tarjeta de productos sin stock
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFB71C1C))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Productos con stock en CERO",
                    fontSize = 16.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$sinStock",
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = { navController.popBackStack() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Volver al Catálogo")
        }
    }
}