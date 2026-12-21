package com.app.grader.ui.pages.typeGrades

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.app.grader.R
import com.app.grader.ui.componets.ButtonState
import com.app.grader.ui.componets.EditScreenInputComp
import com.app.grader.ui.componets.HeaderBack
import com.app.grader.ui.componets.InfoAlertDialogComp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTypeGradeScreen(
    typeGradeId: Int,
    navigateBack: () -> Unit,
    viewModel: EditTypeGradeViewModel = hiltViewModel(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showMinToPassInfoDialog by remember { mutableStateOf(false) }

    LaunchedEffect(typeGradeId) {
        viewModel.loadTypeGrade(typeGradeId)
    }

    if (showMinToPassInfoDialog) {
        InfoAlertDialogComp(
            title = "Mínimo para aprobar",
            message = "Representa la nota mínima que se necesita para aprobar con esta escala. Si se deja vacío se usa la mitad de la nota máxima.",
            onDismiss = { showMinToPassInfoDialog = false },
        )
    }

    HeaderBack(
        snackbarHostState = snackbarHostState,
        title = {
            Text(
                text = if (typeGradeId == -1) "Nueva escala" else "Editar escala",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingItem = {
            ButtonState(
                text = if (typeGradeId == -1) "Crear" else "Guardar",
                isLoading = viewModel.isSaving.value,
                modifier = Modifier.widthIn(min = 88.dp, max = 120.dp),
                onClick = {
                    viewModel.saveOrUpdate(
                        typeGradeId = typeGradeId,
                        onSuccess = navigateBack,
                        onError = { message ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(message)
                            }
                        },
                    )
                },
            )
        },
        navigateBack = navigateBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(10.dp))
            EditScreenInputComp(
                placeHolderText = "Nombre de la escala (ej. Base 5)",
                value = viewModel.title.value,
                onValueChange = viewModel::setTitle,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                leadingIconId = R.drawable.bookmark_outline,
                isError = viewModel.titleError.value,
                maxLength = 40,
                maxLines = 1,
            )
            EditScreenInputComp(
                placeHolderText = "Nota máxima (ej. 5)",
                value = viewModel.maxText.value,
                onValueChange = viewModel::setMaxText,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                leadingIconId = R.drawable.star_outline,
                isError = viewModel.maxError.value,
                maxLength = 5,
                maxLines = 1,
            )
            EditScreenInputComp(
                placeHolderText = "Mínimo para aprobar (opcional)",
                value = viewModel.minToPassText.value,
                onValueChange = viewModel::setMinToPassText,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                leadingIconId = R.drawable.check_outline,
                isError = viewModel.minToPassError.value,
                maxLength = 6,
                maxLines = 1,
                suffix = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showMinToPassInfoDialog = true }) {
                            Icon(
                                painter = painterResource(id = R.drawable.info_outline),
                                contentDescription = "Información sobre Mínimo para aprobar",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
            )
        }
    }
}
