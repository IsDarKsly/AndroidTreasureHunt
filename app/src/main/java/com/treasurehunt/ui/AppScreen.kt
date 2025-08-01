package com.treasurehunt.ui

/*
Devon Thomas
OSU
CS 492
 */


import android.graphics.Paint.Align
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.treasurehunt.R
import com.treasurehunt.model.TreasureClue


enum class AppPhase{
    StartScreen,
    TreasureHunt,
    ClueFound,
    Victory
}

@Composable
fun AppScreen(
    viewModel: GameViewModel = viewModel(),
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = AppPhase.StartScreen.name,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        composable(route = AppPhase.StartScreen.name) {
            DisplayStartScreen(
                viewModel = viewModel,
                navController = navController
            )
        }
        composable(route = AppPhase.TreasureHunt.name) {
            DisplayTreasureHuntScreen(
                viewModel = viewModel,
                navController = navController
            )
        }
        composable(route = AppPhase.ClueFound.name) {
            DisplayClueFoundScreen(
                viewModel = viewModel,
                navController = navController,
                viewModel.targetClue
            )
        }
        composable(route = AppPhase.Victory.name) {
            DisplayVictoryScreen(
                viewModel = viewModel,
                navController = navController,
                viewModel.targetClue
            )
        }
    }
}

@Composable
fun DisplayStartScreen(
    viewModel: GameViewModel,
    navController: NavHostController
) {
    var showHelp by remember { mutableStateOf(false) }

    // Outer container
    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_treasure),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )

        // Column
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top title text
            Text(
                text = stringResource(id = R.string.title_text),
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    shadow = Shadow(
                        color = Color.Black,
                        offset = Offset(0.5f, 0.5f),
                        blurRadius = 10f
                    )
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 100.dp)
            )

            // Bottom buttons section
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .padding(top = 500.dp)
            ) {
                // Play button
                Button(
                    onClick = {
                        viewModel.loadCluesFromResource()
                        viewModel.startTimer()
                        navController.navigate(AppPhase.TreasureHunt.name)
                              },
                    modifier = Modifier.fillMaxWidth(0.7f)
                ) {
                    Text(text = stringResource(id = R.string.start_text))
                }

                // Help button
                Button(
                    onClick = { showHelp = true },
                    modifier = Modifier.fillMaxWidth(0.7f)
                ) {
                    Text(text = stringResource(id = R.string.help_text))
                }
            }
        }
    }

    // Help Popup
    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text(text = stringResource(id = R.string.how_to_text)) },
            text = {
                Text(
                    text = stringResource(id = R.string.help_info_text)
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelp = false }) {
                    Text(text = stringResource(id = R.string.continue_text))
                }
            }
        )
    }
}

@Composable
fun DisplayTreasureHuntScreen(
    viewModel: GameViewModel,
    navController: NavHostController
) {
    var hintClue: TreasureClue? by remember { mutableStateOf(null) }
    var foundClue: TreasureClue? by remember { mutableStateOf(null) }
    var failedClue: TreasureClue? by remember { mutableStateOf(null) }
    var isLoading by remember { mutableStateOf(false) }

    // Outer container
    Box(
        modifier = Modifier
            .fillMaxSize(),
        propagateMinConstraints = true,
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_treasure),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )

        // Column
        Column(
            modifier = Modifier
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top title text
            Text(
                text = stringResource(id = R.string.title_text),
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    shadow = Shadow(
                        color = Color.Black,
                        offset = Offset(0.5f, 0.5f),
                        blurRadius = 3f
                    )
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 100.dp)
            )

            Spacer(modifier = Modifier.height(40.dp))

            // List of Remaining Clues
            LazyColumn(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.SpaceAround,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(viewModel.clues) { item ->
                    /*
                        Clue object will be as such
                        |--------------------|
                        | Clue Desc          |
                        |                    |
                        | Hint     Found It! |
                        |--------------------|
                     */
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .background(Color.Gray),
                        propagateMinConstraints = true,
                        contentAlignment = Alignment.Center,

                    ) {
                        Column (
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ){
                            Log.d("Graphical Clue", "Clue being made visually : ${item.clue}")
                            Text(
                                text = item.clue,
                                color = Color.White,
                                style = androidx.compose.ui.text.TextStyle(
                                    fontSize = 24.sp,
                                    shadow = Shadow(
                                        color = Color.Black,
                                        offset = Offset(0.5f, 0.5f),
                                        blurRadius = 3f
                                    )
                                )
                            )
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                            ) {
                                //Hint button
                                Button(
                                    onClick = {
                                        hintClue = item
                                    },
                                ) {
                                    Text(text = stringResource(R.string.hint_text))
                                }

                                //Found it button
                                Button(
                                    onClick = {
                                        isLoading = true
                                        viewModel.tryCheckClue(
                                            item,
                                            onFound = {
                                                foundClue = item
                                                isLoading = false
                                                      },
                                            onFailed = {
                                                failedClue = item
                                                isLoading = false
                                            }
                                            )
                                    }
                                ) {
                                    Text(stringResource(R.string.found_text))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            Box (
                modifier = Modifier
                    .fillMaxSize(.4f)
                    .background(Color.Gray),
                propagateMinConstraints = true,
                contentAlignment = Alignment.Center
            ) {
                val elapsed = viewModel.elapsedSeconds
                Text(
                    text = "${elapsed}s",
                    color = Color.White,
                    fontSize = 30.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            //Quit Button
            Button(
                onClick = {
                    viewModel.pauseTimer()
                    viewModel.resetTimer()
                    navController.navigate(AppPhase.StartScreen.name)
                },
                modifier = Modifier.fillMaxWidth(0.7f)
            ) {
                Text(text = stringResource(id = R.string.quit_text))
            }
        }
    }

    // Help Popup
    hintClue?.let {
        AlertDialog(
            onDismissRequest = { hintClue = null },
            title = { Text(text = stringResource(id = R.string.hint_text)) },
            text = {
                Text(
                    text = it.hint
                )
            },
            confirmButton = {
                TextButton(onClick = { hintClue = null }) {
                    Text(text = stringResource(id = R.string.continue_text))
                }
            }
        )
    }

    //  We found a clue!
    LaunchedEffect(foundClue) {
        foundClue?.let {
            viewModel.pauseTimer()
            if (viewModel.clues.isEmpty())
                navController.navigate(AppPhase.Victory.name)
            else
                navController.navigate(AppPhase.ClueFound.name)
        }
    }

    //  We failed a clue!
    failedClue?.let {
        AlertDialog(
            onDismissRequest = { failedClue = null },
            title = { Text(text = stringResource(id = R.string.failed_text)) },
            text = {
                Text(
                    text = it.hint
                )
            },
            confirmButton = {
                TextButton(onClick = { failedClue = null }) {
                    Text(text = stringResource(id = R.string.continue_text))
                }
            }
        )
    }

    // Loading popup
    if (isLoading) {
        Dialog(onDismissRequest = { /* Disable dismiss while loading */ }) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(Color.White, shape = RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
fun DisplayClueFoundScreen(
    viewModel: GameViewModel,
    navController: NavHostController,
    clue: TreasureClue
) {
    // Outer container
    Box(
        modifier = Modifier
            .fillMaxSize(),
        propagateMinConstraints = true,
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_treasure),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )

        // Column
        Column(
            modifier = Modifier
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top title text
            Text(
                text = stringResource(id = R.string.title_text),
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    shadow = Shadow(
                        color = Color.Black,
                        offset = Offset(0.5f, 0.5f),
                        blurRadius = 3f
                    )
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 100.dp)
            )

            Spacer(modifier = Modifier.height(40.dp))


            // Good Job Text
            Text(
                text = stringResource(id = R.string.good_job_text),
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    shadow = Shadow(
                        color = Color.Black,
                        offset = Offset(0.5f, 0.5f),
                        blurRadius = 3f
                    )
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 100.dp)
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Information Text
            Text(
                text = clue.info,
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    shadow = Shadow(
                        color = Color.Black,
                        offset = Offset(0.5f, 0.5f),
                        blurRadius = 3f
                    )
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 100.dp)
            )
            Spacer(modifier = Modifier.height(40.dp))

            Box (
                modifier = Modifier
                    .fillMaxSize(.4f)
                    .background(Color.Gray),
                propagateMinConstraints = true,
                contentAlignment = Alignment.Center
            ) {
                val elapsed = viewModel.elapsedSeconds
                Text(
                    text = "${elapsed}s",
                    color = Color.White,
                    fontSize = 30.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = {
                    viewModel.startTimer()
                    navController.navigate(AppPhase.TreasureHunt.name)
                }
            ) {
                Text(text = stringResource(id = R.string.continue_text))
            }
        }
    }
}

@Composable
fun DisplayVictoryScreen(
    viewModel: GameViewModel,
    navController: NavHostController,
    clue: TreasureClue
) {
    // Outer container
    Box(
        modifier = Modifier
            .fillMaxSize(),
        propagateMinConstraints = true,
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_treasure),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )

        // Column
        Column(
            modifier = Modifier
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(id = R.string.title_text),
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    shadow = Shadow(
                        color = Color.Black,
                        offset = Offset(0.5f, 0.5f),
                        blurRadius = 3f
                    )
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 100.dp)
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Congratulation Text
            Text(
                text = stringResource(id = R.string.congrats_text),
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    shadow = Shadow(
                        color = Color.Black,
                        offset = Offset(0.5f, 0.5f),
                        blurRadius = 3f
                    )
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 100.dp)
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Information Text
            Text(
                text = clue.info,
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    shadow = Shadow(
                        color = Color.Black,
                        offset = Offset(0.5f, 0.5f),
                        blurRadius = 3f
                    )
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 100.dp)
            )
            Spacer(modifier = Modifier.height(40.dp))

            Box (
                modifier = Modifier
                    .fillMaxSize(.4f)
                    .background(Color.Gray),
                propagateMinConstraints = true,
                contentAlignment = Alignment.Center
            ) {
                val elapsed = viewModel.elapsedSeconds
                Text(
                    text = "${elapsed}s",
                    color = Color.White,
                    fontSize = 30.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = {
                    viewModel.resetTimer()
                    navController.navigate(AppPhase.StartScreen.name)
                }
            ) {
                Text(text = stringResource(id = R.string.home_text))
            }
        }
    }
}
