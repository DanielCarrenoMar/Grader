package com.app.grader.ui.componets

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.grader.R
import com.app.grader.ui.theme.AppIcons
import com.app.grader.ui.theme.IconLarge
import com.app.grader.ui.testing.TestTags
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch

@Composable
private fun MyNavigationDrawerItem(title:String, icon:ImageVector, testTag: String? = null, onClick:(()->Unit)?){
    NavigationDrawerItem(
        modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
        label = {
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 5.dp)
            )
        },
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(IconLarge),
            )
        },
        selected = onClick == null,
        onClick = { onClick?.invoke() },
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeaderMenu(
    title: String,
    navigateHome: (() -> Unit)?,
    navigateAllGrades: (() -> Unit)?,
    navigateRecord: (() -> Unit)?,
    navigateConfig: (() -> Unit)?,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    topAppBarColors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
        scrolledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        navigationIconContentColor = MaterialTheme.colorScheme.primary,
        titleContentColor = MaterialTheme.colorScheme.onBackground,
        subtitleContentColor = MaterialTheme.colorScheme.onBackground,
        actionIconContentColor = MaterialTheme.colorScheme.primary,
    ),
    content: @Composable (PaddingValues) -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    LaunchedEffect(Unit) {
        scope.launch {
            drawerState.close()
        }
    }

    ModalNavigationDrawer(
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(Modifier.height(12.dp))
                    Row (verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(2.dp)){
                        Image(
                            painter = painterResource(id = R.drawable.logo),
                            contentDescription = "logo",
                            modifier = Modifier.size(70.dp),
                        )
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.secondary)
                    }
                    HorizontalDivider()
                    MyNavigationDrawerItem(
                        title = stringResource(R.string.nav_courses),
                        icon = AppIcons.Home,
                        testTag = TestTags.NAV_HOME,
                        onClick = navigateHome
                    )
                    MyNavigationDrawerItem(
                        title = stringResource(R.string.nav_grades),
                        icon = AppIcons.Star,
                        testTag = TestTags.NAV_ALL_GRADES,
                        onClick = navigateAllGrades
                    )
                    MyNavigationDrawerItem(
                        title = stringResource(R.string.nav_records),
                        icon = AppIcons.BookOpen,
                        testTag = TestTags.NAV_RECORD,
                        onClick = navigateRecord
                    )
                    MyNavigationDrawerItem(
                        title = stringResource(R.string.nav_settings),
                        icon = AppIcons.Settings,
                        testTag = TestTags.NAV_CONFIG,
                        onClick = navigateConfig
                    )
                }
            }
        },
        drawerState = drawerState
    ) {
        HeaderScaffold(
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            scrollBehavior = scrollBehavior,
            snackbarHostState = snackbarHostState,
            topAppBarColors = topAppBarColors,
            icon = AppIcons.Menu,
            onClickIcon = {
                scope.launch {
                    drawerState.open()
                }
            },
            modifier = modifier,
        ) { innerPadding ->
            content(innerPadding)
        }
    }
}