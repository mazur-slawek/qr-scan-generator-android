package software.mazur.qrezzy.composeapp.feature.generator.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTextInput
import software.mazur.qrezzy.composeapp.feature.generator.mapper.keyboardOptions
import software.mazur.qrezzy.composeapp.feature.generator.mapper.maxLength
import software.mazur.qrezzy.composeapp.feature.generator.mapper.placeholderRes
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrFieldError
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInput
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInputField
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.generator_enter_data
import software.mazur.qrezzy.composeapp.resources.qr_input_field_error_max_length

@Composable
fun SharedQrTypeForm(
    qrInput: SharedQrInput,
    fieldErrors: Map<SharedQrInputField, SharedQrFieldError>,
    onChange: (field: SharedQrInputField, value: String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (qrInput) {
        is SharedQrInput.Text -> {
            SharedQrTextField(
                title = stringResource(QrezzyRes.string.generator_enter_data),
                field = SharedQrInputField.Text,
                value = qrInput.text,
                fieldErrors = fieldErrors,
                onChange = onChange
            )
        }

        is SharedQrInput.Url -> {
            SharedQrTextField(
                title = stringResource(QrezzyRes.string.generator_enter_data),
                field = SharedQrInputField.Url,
                value = qrInput.url,
                fieldErrors = fieldErrors,
                onChange = onChange
            )
        }

        is SharedQrInput.Phone -> {
            SharedQrTextField(
                title = stringResource(QrezzyRes.string.generator_enter_data),
                field = SharedQrInputField.Phone,
                value = qrInput.phoneNumber,
                fieldErrors = fieldErrors,
                onChange = onChange
            )
        }

        is SharedQrInput.Email -> {
            FormColumn(modifier = modifier) {
                SharedQrTextField(
                    title = stringResource(QrezzyRes.string.generator_enter_data),
                    field = SharedQrInputField.EmailAddress,
                    value = qrInput.email,
                    fieldErrors = fieldErrors,
                    onChange = onChange
                )
                SharedQrTextField(
                    field = SharedQrInputField.EmailSubject,
                    value = qrInput.subject,
                    fieldErrors = fieldErrors,
                    onChange = onChange
                )
                SharedQrTextField(
                    field = SharedQrInputField.EmailBody,
                    value = qrInput.body,
                    fieldErrors = fieldErrors,
                    onChange = onChange
                )
            }
        }

        is SharedQrInput.Wifi -> {
            FormColumn(modifier = modifier) {
                SharedQrTextField(
                    title = stringResource(QrezzyRes.string.generator_enter_data),
                    field = SharedQrInputField.WifiSsid,
                    value = qrInput.ssid,
                    fieldErrors = fieldErrors,
                    onChange = onChange
                )
                SharedQrTextField(
                    field = SharedQrInputField.WifiPassword,
                    value = qrInput.password,
                    fieldErrors = fieldErrors,
                    onChange = onChange
                )
            }
        }

        is SharedQrInput.Contact -> {
            FormColumn(modifier = modifier) {
                SharedQrTextField(
                    title = stringResource(QrezzyRes.string.generator_enter_data),
                    field = SharedQrInputField.ContactFirstName,
                    value = qrInput.firstName,
                    fieldErrors = fieldErrors,
                    onChange = onChange
                )
                SharedQrTextField(
                    field = SharedQrInputField.ContactLastName,
                    value = qrInput.lastName,
                    fieldErrors = fieldErrors,
                    onChange = onChange
                )
                SharedQrTextField(
                    field = SharedQrInputField.ContactPhone,
                    value = qrInput.phone,
                    fieldErrors = fieldErrors,
                    onChange = onChange
                )
                SharedQrTextField(
                    field = SharedQrInputField.ContactEmail,
                    value = qrInput.email,
                    fieldErrors = fieldErrors,
                    onChange = onChange
                )
                SharedQrTextField(
                    field = SharedQrInputField.ContactCompany,
                    value = qrInput.company,
                    fieldErrors = fieldErrors,
                    onChange = onChange
                )
            }
        }

        is SharedQrInput.Sms -> {
            FormColumn(modifier = modifier) {
                SharedQrTextField(
                    title = stringResource(QrezzyRes.string.generator_enter_data),
                    field = SharedQrInputField.SmsPhone,
                    value = qrInput.phoneNumber,
                    fieldErrors = fieldErrors,
                    onChange = onChange
                )
                SharedQrTextField(
                    field = SharedQrInputField.SmsMessage,
                    value = qrInput.message,
                    fieldErrors = fieldErrors,
                    onChange = onChange
                )
            }
        }

        is SharedQrInput.GeoLocation -> {
            FormColumn(modifier = modifier) {
                SharedQrTextField(
                    title = stringResource(QrezzyRes.string.generator_enter_data),
                    field = SharedQrInputField.GeoLatitude,
                    value = qrInput.latitude,
                    fieldErrors = fieldErrors,
                    onChange = onChange
                )
                SharedQrTextField(
                    field = SharedQrInputField.GeoLongitude,
                    value = qrInput.longitude,
                    fieldErrors = fieldErrors,
                    onChange = onChange
                )
            }
        }
    }
}

@Composable
private fun FormColumn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BrutalSpacing.Space12)
    ) {
        content()
    }
}

@Composable
private fun SharedQrTextField(
    value: String,
    field: SharedQrInputField,
    fieldErrors: Map<SharedQrInputField, SharedQrFieldError>,
    onChange: (field: SharedQrInputField, value: String) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null
) {
    val error = fieldErrors[field]
    val errorText = when (error) {
        is SharedQrFieldError.MaxLength -> stringResource(QrezzyRes.string.qr_input_field_error_max_length, error.maxLength)
        null -> null
    }
    BrutalTextInput(
        value = value,
        title = title,
        placeholder = stringResource(field.placeholderRes),
        modifier = modifier.fillMaxWidth(),
        onValueChange = { newValue -> onChange(field, newValue) },
        singleLine = field !== SharedQrInputField.Text && field !== SharedQrInputField.EmailBody,
        maxLength = field.maxLength + 1,
        keyboardOptions = field.keyboardOptions,
        errorText = errorText
    )
}
