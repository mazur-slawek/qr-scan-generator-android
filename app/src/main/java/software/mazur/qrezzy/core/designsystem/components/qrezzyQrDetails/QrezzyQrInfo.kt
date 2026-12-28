package software.mazur.qrezzy.core.designsystem.components.qrezzyQrDetails

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.jetbrains.compose.resources.painterResource
import software.mazur.brutalkit.BrutalNotice
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_privacy
import software.mazur.qrezzy.R
import software.mazur.qrezzy.domain.qr.model.Qr

@Composable
fun QrezzyQrInfo(qr: Qr, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(QrezzyQrDetailsDefaults.sectionSpacing))
        QrezzyQrInfoContent(qr = qr)
        Spacer(modifier = Modifier.height(QrezzyQrDetailsDefaults.sectionSpacing))
        QrezzyQrInfoDetails(qr = qr)
        Spacer(modifier = Modifier.height(QrezzyQrDetailsDefaults.sectionSpacing))
        BrutalNotice(
            illustration = painterResource(BrutalResources.drawable.qrezzy_mascot_privacy),
            title = stringResource(R.string.qr_security_tip_title),
            description = stringResource(R.string.qr_security_tip_description)
        )
    }
}

private object QrezzyQrDetailsDefaults {
    val sectionSpacing = BrutalSpacing.Space16
}
