package com.sample.financetracker.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sample.financetracker.core.designsystem.component.FinanceTextField
import com.sample.financetracker.core.designsystem.component.PrimaryButton
import com.sample.financetracker.core.designsystem.theme.SheetShape
import com.sample.financetracker.domain.usecase.MAX_NAME_LENGTH

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditSheet(
    initialName: String,
    initialEmail: String,
    viewModel: ProfileViewModel,
    onDismiss: () -> Unit,
) {
    val editState by viewModel.editState.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf(initialName) }
    var email by rememberSaveable { mutableStateOf(initialEmail) }

    LaunchedEffect(viewModel) {
        viewModel.clearEditError()
        viewModel.saved.collect { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = SheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Edit profile", style = MaterialTheme.typography.headlineSmall)

            FinanceTextField(
                value = name,
                onValueChange = { if (it.length <= MAX_NAME_LENGTH) name = it },
                label = "Full name",
                modifier = Modifier.fillMaxWidth(),
            )
            FinanceTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email",
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )

            editState.error?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }

            PrimaryButton(
                text = if (editState.isSaving) "Saving…" else "Save changes",
                enabled = name.isNotBlank() && !editState.isSaving,
                modifier = Modifier.fillMaxWidth(),
                onClick = { viewModel.save(name, email) },
            )
        }
    }
}
