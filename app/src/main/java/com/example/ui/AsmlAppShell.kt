package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.BuildConfig
import com.example.data.UserRole
import com.example.ui.components.CenterLogoImage
import com.example.ui.components.UserAvatarImage
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CustomerBookingsScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.ProfileAndLogoScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.shareAsmlApp
import com.example.ui.theme.ClinicalMonoStyle
import kotlinx.coroutines.launch

object AppRoutes {
  const val ROUTE_HOME = "home"
  const val ROUTE_BOOKINGS = "bookings"
  const val ROUTE_REPORTS = "reports"
  const val ROUTE_ADMIN = "admin"
  const val ROUTE_PROFILE = "profile"
  const val ROUTE_SETTINGS = "settings"
  const val ROUTE_ABOUT = "about"
}

private data class NavDestinationItem(
  val route: String,
  val label: String,
  val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsmlAppShell(
  uiState: AppUiState,
  viewModel: MainViewModel,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(uiState.snackbarMessage) {
    val msg = uiState.snackbarMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  val currentUser = uiState.currentUser
  if (uiState.isSessionInitializing || currentUser == null) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
          CenterLogoImage(branding = uiState.branding, size = 64.dp)
          CircularProgressIndicator(modifier = Modifier.size(32.dp))
          Text(
            text = "Syncing your ASML diagnostic profile...",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    return
  }

  val context = LocalContext.current
  val navController = rememberNavController()
  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val scope = rememberCoroutineScope()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val hasAdminAccess = currentUser.role.hasAdminAccess
  val currentRoute = navBackStackEntry?.destination?.route
    ?: if (hasAdminAccess) AppRoutes.ROUTE_ADMIN else AppRoutes.ROUTE_HOME

  val startRoute = if (hasAdminAccess) AppRoutes.ROUTE_ADMIN else AppRoutes.ROUTE_HOME

  val primaryNavItems = remember(currentUser.role) {
    if (hasAdminAccess) {
      listOf(
        NavDestinationItem(
          AppRoutes.ROUTE_ADMIN,
          if (currentUser.role == UserRole.OWNER) "Owner Panel" else "Admin Panel",
          Icons.Filled.AdminPanelSettings,
        ),
        NavDestinationItem(AppRoutes.ROUTE_HOME, "Test Catalog", Icons.Filled.Home),
        NavDestinationItem(AppRoutes.ROUTE_PROFILE, "Profile & Logo", Icons.Filled.Person),
        NavDestinationItem(AppRoutes.ROUTE_SETTINGS, "Settings", Icons.Filled.Settings),
      )
    } else {
      listOf(
        NavDestinationItem(AppRoutes.ROUTE_HOME, "Home", Icons.Filled.Home),
        NavDestinationItem(AppRoutes.ROUTE_BOOKINGS, "Bookings", Icons.AutoMirrored.Filled.EventNote),
        NavDestinationItem(AppRoutes.ROUTE_REPORTS, "Reports", Icons.Filled.PictureAsPdf),
        NavDestinationItem(AppRoutes.ROUTE_PROFILE, "Profile", Icons.Filled.Person),
      )
    }
  }

  fun navigateTo(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
    scope.launch { drawerState.close() }
  }

  ModalNavigationDrawer(
    drawerState = drawerState,
    drawerContent = {
      ModalDrawerSheet(modifier = Modifier.width(304.dp)) {
        Column(
          modifier = Modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState()),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
              .padding(horizontal = 18.dp, vertical = 20.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              CenterLogoImage(branding = uiState.branding, size = 48.dp)
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "asml_test",
                  style = ClinicalMonoStyle,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = uiState.branding.centerName,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              UserAvatarImage(avatarUri = currentUser.avatarUri, fullName = currentUser.fullName, size = 44.dp)
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = currentUser.fullName,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = currentUser.email,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Spacer(Modifier.height(8.dp))
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.primary,
            ) {
              Text(
                text = currentUser.role.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }

          Spacer(Modifier.height(8.dp))

          NavigationDrawerItem(
            label = { Text("Home & Test Catalog") },
            selected = currentRoute == AppRoutes.ROUTE_HOME,
            onClick = { navigateTo(AppRoutes.ROUTE_HOME) },
            icon = { Icon(Icons.Filled.Home, contentDescription = null) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
          )
          if (hasAdminAccess) {
            NavigationDrawerItem(
              label = { Text(if (currentUser.role == UserRole.OWNER) "Owner & Admin Panel" else "Admin Panel") },
              selected = currentRoute == AppRoutes.ROUTE_ADMIN,
              onClick = { navigateTo(AppRoutes.ROUTE_ADMIN) },
              icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null) },
              modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
            )
          }
          NavigationDrawerItem(
            label = { Text("My Bookings & Tracking") },
            selected = currentRoute == AppRoutes.ROUTE_BOOKINGS,
            onClick = { navigateTo(AppRoutes.ROUTE_BOOKINGS) },
            icon = { Icon(Icons.AutoMirrored.Filled.EventNote, contentDescription = null) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
          )
          NavigationDrawerItem(
            label = { Text("Lab Reports (PDF)") },
            selected = currentRoute == AppRoutes.ROUTE_REPORTS,
            onClick = { navigateTo(AppRoutes.ROUTE_REPORTS) },
            icon = { Icon(Icons.Filled.PictureAsPdf, contentDescription = null) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
          )
          NavigationDrawerItem(
            label = { Text("Profile & Change Logo") },
            selected = currentRoute == AppRoutes.ROUTE_PROFILE,
            onClick = { navigateTo(AppRoutes.ROUTE_PROFILE) },
            icon = { Icon(Icons.Filled.Person, contentDescription = null) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
          )
          NavigationDrawerItem(
            label = { Text("Settings") },
            selected = currentRoute == AppRoutes.ROUTE_SETTINGS,
            onClick = { navigateTo(AppRoutes.ROUTE_SETTINGS) },
            icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
          )
          NavigationDrawerItem(
            label = { Text("About Centre") },
            selected = currentRoute == AppRoutes.ROUTE_ABOUT,
            onClick = { navigateTo(AppRoutes.ROUTE_ABOUT) },
            icon = { Icon(Icons.Filled.Info, contentDescription = null) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
          )

          HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp))

          NavigationDrawerItem(
            label = { Text("Share App") },
            selected = false,
            onClick = {
              scope.launch { drawerState.close() }
              shareAsmlApp(context)
            },
            icon = { Icon(Icons.Filled.Share, contentDescription = null) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding).testTag("drawer_share_button"),
          )
          NavigationDrawerItem(
            label = { Text("Sign Out") },
            selected = false,
            onClick = {
              scope.launch { drawerState.close() }
              viewModel.logout()
            },
            icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding).testTag("drawer_logout_button"),
          )

          Spacer(Modifier.weight(1f))
          Text(
            text = "asml_test • v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
            style = ClinicalMonoStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
          )
        }
      }
    },
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavRail = maxWidth >= 720.dp

      Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
          TopAppBar(
            title = {
              Row(verticalAlignment = Alignment.CenterVertically) {
                CenterLogoImage(branding = uiState.branding, size = 34.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                  Text(
                    text = uiState.branding.centerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = when (currentUser.role) {
                      UserRole.OWNER -> "Owner Mode • Full Access"
                      UserRole.ADMIN -> "Admin Mode • asml_test"
                      UserRole.CUSTOMER -> "Home Diagnostics • asml_test"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            },
            navigationIcon = {
              IconButton(
                onClick = { scope.launch { drawerState.open() } },
                modifier = Modifier.testTag("open_drawer_button"),
              ) {
                Icon(Icons.Filled.Menu, contentDescription = "Open navigation drawer")
              }
            },
            actions = {
              IconButton(
                onClick = { shareAsmlApp(context) },
                modifier = Modifier.testTag("topbar_share_button"),
              ) {
                Icon(Icons.Filled.Share, contentDescription = "Share asml_test")
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
            ),
          )
        },
        bottomBar = {
          if (!useNavRail) {
            NavigationBar {
              primaryNavItems.forEach { item ->
                NavigationBarItem(
                  selected = currentRoute == item.route,
                  onClick = { navigateTo(item.route) },
                  icon = { Icon(item.icon, contentDescription = item.label) },
                  label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          if (useNavRail) {
            NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
              Spacer(Modifier.height(12.dp))
              primaryNavItems.forEach { item ->
                NavigationRailItem(
                  selected = currentRoute == item.route,
                  onClick = { navigateTo(item.route) },
                  icon = { Icon(item.icon, contentDescription = item.label) },
                  label = { Text(item.label) },
                )
              }
            }
          }

          NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier.weight(1f).fillMaxHeight(),
          ) {
            composable(AppRoutes.ROUTE_HOME) {
              CustomerHomeScreen(
                uiState = uiState,
                viewModel = viewModel,
                onNavigateToBookings = { navigateTo(AppRoutes.ROUTE_BOOKINGS) },
                onNavigateToReports = { navigateTo(AppRoutes.ROUTE_REPORTS) },
              )
            }
            composable(AppRoutes.ROUTE_BOOKINGS) {
              CustomerBookingsScreen(
                uiState = uiState,
                viewModel = viewModel,
                reportsOnly = false,
              )
            }
            composable(AppRoutes.ROUTE_REPORTS) {
              CustomerBookingsScreen(
                uiState = uiState,
                viewModel = viewModel,
                reportsOnly = true,
              )
            }
            composable(AppRoutes.ROUTE_ADMIN) {
              AdminDashboardScreen(
                uiState = uiState,
                viewModel = viewModel,
              )
            }
            composable(AppRoutes.ROUTE_PROFILE) {
              ProfileAndLogoScreen(
                uiState = uiState,
                viewModel = viewModel,
              )
            }
            composable(AppRoutes.ROUTE_SETTINGS) {
              SettingsScreen(
                uiState = uiState,
                viewModel = viewModel,
                onNavigateAbout = { navigateTo(AppRoutes.ROUTE_ABOUT) },
              )
            }
            composable(AppRoutes.ROUTE_ABOUT) {
              AboutScreen(uiState = uiState)
            }
          }
        }
      }
    }
  }
}
