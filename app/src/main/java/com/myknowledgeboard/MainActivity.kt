package com.myknowledgeboard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.myknowledgeboard.ui.MyKnowledgeBoardApp
import com.myknowledgeboard.ui.theme.MyKnowledgeBoardTheme
import com.myknowledgeboard.viewmodel.KnowledgeViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: KnowledgeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyKnowledgeBoardTheme {
                MyKnowledgeBoardApp(viewModel = viewModel)
            }
        }
    }
}
