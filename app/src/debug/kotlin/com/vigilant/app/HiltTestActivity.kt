package com.vigilant.app

import androidx.activity.ComponentActivity
import dagger.hilt.android.AndroidEntryPoint

/** Empty Hilt host so UI integration tests can render real routes with real ViewModels. */
@AndroidEntryPoint
class HiltTestActivity : ComponentActivity()
