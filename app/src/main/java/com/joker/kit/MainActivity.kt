package com.joker.kit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.joker.kit.core.designsystem.theme.AppTheme
import com.joker.kit.core.navigation.AppNavigator
import com.joker.kit.feature.ledger.LedgerRoute
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * 应用的主Activity
 * 使用@AndroidEntryPoint注解标记为Hilt依赖注入的入口点
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var navigator: AppNavigator

    override fun onCreate(savedInstanceState: Bundle?) {
        // 启动页
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // 启用边缘到边缘的显示效果
        enableEdgeToEdge()
        // 设置Compose内容
        setContent {
            // 应用主题包装
            AppTheme {
                // 直接顯示記帳主畫面
                LedgerRoute()
            }
        }

        // 不让启动界面一直显示
        splashScreen.setKeepOnScreenCondition {
            false
        }
    }
}
