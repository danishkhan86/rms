package com.example.restaurantreviews.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restaurantreviews.ui.AppViewModelProvider
import com.example.restaurantreviews.ui.components.RatingInput
import com.example.restaurantreviews.ui.components.priceLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormScaffold(
    title: String,
    onClose: () -> Unit,
    onSave: () -> Unit,
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Cancel") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
            Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text("Save") }
        }
    }
}

@Composable
private fun RequiredField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    showError: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val isError = showError && value.isBlank()
    val supporting: (@Composable () -> Unit)? = if (isError) {
        { Text("Required") }
    } else {
        null
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = isError,
        supportingText = supporting,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            keyboardType = keyboardType,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun RestaurantEditScreen(
    onDone: () -> Unit,
    viewModel: RestaurantEditViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val form = viewModel.form
    FormScaffold(
        title = if (viewModel.isEditing) "Edit restaurant" else "New restaurant",
        onClose = onDone,
        onSave = { viewModel.save(onSaved = onDone) },
    ) {
        RequiredField("Name", form.name, { viewModel.update(form.copy(name = it)) }, viewModel.showErrors)
        RequiredField("Cuisine (e.g. Italian)", form.cuisine, { viewModel.update(form.copy(cuisine = it)) }, viewModel.showErrors)
        RequiredField("Address", form.address, { viewModel.update(form.copy(address = it)) }, viewModel.showErrors)
        OutlinedTextField(
            value = form.phone,
            onValueChange = { viewModel.update(form.copy(phone = it)) },
            label = { Text("Phone (optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Price level", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (level in 1..4) {
                FilterChip(
                    selected = form.priceLevel == level,
                    onClick = { viewModel.update(form.copy(priceLevel = level)) },
                    label = { Text(priceLabel(level)) },
                )
            }
        }
    }
}

@Composable
fun ReviewEditScreen(
    onDone: () -> Unit,
    viewModel: ReviewEditViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val form = viewModel.form
    val title = (if (viewModel.isEditing) "Edit review" else "New review") +
        viewModel.restaurantName.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()

    FormScaffold(title = title, onClose = onDone, onSave = { viewModel.save(onSaved = onDone) }) {
        RequiredField("Reviewer name", form.reviewerName, { viewModel.update(form.copy(reviewerName = it)) }, viewModel.showErrors)

        RatingInput("Overall rating", form.rating, { viewModel.update(form.copy(rating = it)) })
        if (viewModel.showErrors && form.rating == 0) {
            Text("Choose an overall rating", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        HorizontalDivider()
        RatingInput("Food", form.foodRating, { viewModel.update(form.copy(foodRating = it)) }, optional = true)
        RatingInput("Service", form.serviceRating, { viewModel.update(form.copy(serviceRating = it)) }, optional = true)
        RatingInput("Ambience", form.ambienceRating, { viewModel.update(form.copy(ambienceRating = it)) }, optional = true)
        HorizontalDivider()

        OutlinedTextField(
            value = form.title,
            onValueChange = { viewModel.update(form.copy(title = it)) },
            label = { Text("Headline (optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.comment,
            onValueChange = { viewModel.update(form.copy(comment = it)) },
            label = { Text("Comment (optional)") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp),
        )
    }
}
