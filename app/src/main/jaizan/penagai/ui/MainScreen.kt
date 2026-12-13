import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Slider

// Tambahkan enum untuk ukuran teks
enum class TextSize(val label: String, val titleSize: Float, val contentSize: Float) {
// ... existing code ...
    onSave: (String, String, String, String, String) -> Unit,
    textSize: TextSize,
    onTextSizeChange: (TextSize) -> Unit
) {
    var showFormattingOptions by remember { mutableStateOf(false) }
    var showFab by remember { mutableStateOf(false) }
// ... existing code ...
    var selectedIconName by remember { mutableStateOf(note?.iconName ?: "Note") }
    var selectedColor by remember { mutableStateOf(note?.color ?: "#2196F3") }
    val colorPalette = listOf(
        "#2196F3", "#F44336", "#4CAF50", "#FFEB3B", "#FF9800", "#9C27B0", "#00BCD4", "#E91E63"
    )
    var showColorPalette by remember { mutableStateOf(false) }
    var contentFontSize by remember { mutableStateOf(note?.content?.length?.toFloat() ?: 18f) }
    // Tambahan untuk alignment catatan
    var selectedAlignment by remember { mutableStateOf(
        when (note?.alignment) {
// ... existing code ...
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal=16.dp)) {
                            Slider(
                                value = contentFontSize,
                                onValueChange = { contentFontSize = it },
                                valueRange = 10f..25f,
                                steps = 14
                            )
                            Text(
                                text = "Ukuran Teks: ${contentFontSize.toInt()} sp",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }
                        IconButton(
                            onClick = { showColorPalette = true },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
// ... existing code ...

</rewritten_file> 