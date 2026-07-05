# Activity & Navigation Templates

---

## NavHost

```kotlin
package <PACKAGE>.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import <PACKAGE>.presentation.screen.<Feature>Screen
import <PACKAGE>.util.<Feature>Constants

@Composable
fun <Feature>NavHost(
    navController: NavHostController = rememberNavController(),
    onBackClick: () -> Unit,
) {
    NavHost(navController = navController, startDestination = <Feature>Constants.HOME_ROUTE) {
        composable(<Feature>Constants.HOME_ROUTE) {
            <Feature>Screen(onBackClick = onBackClick)
        }
    }
}
```

---

## Activity

```kotlin
package <PACKAGE>.presentation.activity

import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.vodafone.usage_consumption.utils.setupLocale
import dagger.hilt.android.AndroidEntryPoint
import vodafone.vis.engezly.ui.base.compose.BaseCompose
import <PACKAGE>.presentation.navigation.<Feature>NavHost
// [IF CASH]
// import androidx.navigation.compose.rememberNavController
// import vodafone.vis.engezly.cash.common.base.CashComposeWrapper

@AndroidEntryPoint
class <Feature>Activity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // ── [IF DEFAULT / NOT CASH] ──
            BaseCompose {
                <Feature>NavHost(onBackClick = { finish() })
            }
            // ── [IF CASH] replace BaseCompose block above with: ──
            // CashComposeWrapper {
            //     <Feature>NavHost(
            //         navController = rememberNavController(),
            //         onBackClick = { finish() }
            //     )
            // }
        }
    }

    // ALL modules must always include this
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ContextWrapper(newBase.setupLocale()))
    }
}
```

**Rules:**
- Always `ComponentActivity` + `@AndroidEntryPoint`.
- Wrapper matches module type: `BaseCompose` for default/red/checkout, `CashComposeWrapper` for cash.
- `attachBaseContext` with `setupLocale()` is required in ALL modules.
- No `onResume()`, no `AnalyticsManager` calls.
- See REFERENCE.md §5 for the full module → wrapper/network mapping.
