package io.github.shaoxianshi.gallery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.shaoxianshi.gallery.ui.gallery.GalleryApp
import io.github.shaoxianshi.gallery.ui.theme.GalleryTheme


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GalleryTheme {
                GalleryApp()
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GalleryAppPreview() {
    GalleryTheme {
        GalleryApp()
    }
}
