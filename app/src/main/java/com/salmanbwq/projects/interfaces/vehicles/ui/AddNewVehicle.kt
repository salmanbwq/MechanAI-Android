package com.salmanbwq.projects.interfaces.vehicles.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@Composable
fun AddVehicleDialog(
    prefillVin: String? = null,
    onDismissRequest: () -> Unit,
    onVehicleAdded: (brand: String, model: String, year: String, fuel: String, vin: String) -> Unit
) {
    var brand    by remember { mutableStateOf("") }
    var model    by remember { mutableStateOf("") }
    var year     by remember { mutableStateOf("") }
    var vin      by remember(prefillVin) { mutableStateOf(prefillVin ?: "") }
    var fuel     by remember { mutableStateOf("Gasolina") }
    var expanded by remember { mutableStateOf(false) }

    val fuelOptions = listOf("Gasolina", "Diésel", "Eléctrico", "Híbrido")
    val isValid = brand.isNotBlank() && model.isNotBlank() &&
            year.isNotBlank() && vin.length == 17

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Añadir vehículo",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                if (prefillVin != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            "VIN detectado automáticamente",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Marca") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Modelo") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = year,
                    onValueChange = { if (it.length <= 4) year = it.filter { c -> c.isDigit() } },
                    label = { Text("Año") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = vin,
                    onValueChange = { vin = it.uppercase().take(17) },
                    label = { Text("VIN (17 caracteres)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    readOnly = prefillVin != null,
                    isError = vin.isNotEmpty() && vin.length != 17,
                    supportingText = {
                        if (vin.isNotEmpty() && vin.length != 17)
                            Text("${vin.length}/17 caracteres")
                    }
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = fuel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Combustible") },
                        trailingIcon = {
                            IconButton(onClick = { expanded = !expanded }) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().clickable { expanded = true }
                    )
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        fuelOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = { fuel = option; expanded = false }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismissRequest) { Text("Cancelar") }
                    Button(
                        onClick = { onVehicleAdded(brand, model, year, fuel, vin) },
                        enabled = isValid
                    ) { Text("Añadir") }
                }
            }
        }
    }
}