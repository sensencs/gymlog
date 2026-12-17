package com.example.gymlog.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.gymlog.R

/** 用户信息编辑字段：设置页折叠模块内嵌与独立编辑页共用，UI 只渲染 UiState。 */
@Composable
fun UserProfileFormFields(
    uiState: UserProfileEditUiState,
    onNameChange: (String) -> Unit,
    onAgeChange: (String) -> Unit,
    onHeightChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (uiState.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        Text(
            text = stringResource(R.string.user_profile_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = uiState.name,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.user_profile_name_label)) },
            singleLine = true,
            isError = uiState.errors.name != null,
            supportingText = uiState.errors.name?.let { message -> { Text(message) } },
        )
        OutlinedTextField(
            value = uiState.age,
            onValueChange = onAgeChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.user_profile_age_label)) },
            singleLine = true,
            isError = uiState.errors.age != null,
            supportingText = uiState.errors.age?.let { message -> { Text(message) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        OutlinedTextField(
            value = uiState.heightText,
            onValueChange = onHeightChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.user_profile_height_label)) },
            singleLine = true,
            isError = uiState.errors.height != null,
            supportingText = uiState.errors.height?.let { message -> { Text(message) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        OutlinedTextField(
            value = uiState.weightText,
            onValueChange = onWeightChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.user_profile_weight_label)) },
            singleLine = true,
            isError = uiState.errors.weight != null,
            supportingText = uiState.errors.weight?.let { message -> { Text(message) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        uiState.errorMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Button(
            onClick = onSave,
            enabled = !uiState.isSaving && !uiState.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(
                stringResource(
                    if (uiState.isSaving) R.string.user_profile_saving else R.string.save,
                ),
            )
        }
    }
}
