package uk.RyanDale.CabinCrew

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Screen
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.utils.ScreenUtils
import com.badlogic.gdx.utils.viewport.ScreenViewport

// Todo: Convert to parent class
// Todo: make children screens
class GameScreen : Screen
{
    // Member Data:
    private lateinit var batch: SpriteBatch
    private lateinit var stage: Stage
    private lateinit var controls: Controls
    private lateinit var player : Player
    private var gameObjects : MutableList<GameObject> = mutableListOf()

    // Member Functions:
    override fun show()
    {
        // Batch:
        batch = SpriteBatch()
        stage = Stage(ScreenViewport(), batch)

        // Controls:
        controls = Controls(stage)

        // Player:
        player = Player()
        controls.AddInputReceiver(player)
        gameObjects.add(player)
    }

    fun Logic(delta : Float)
    {
        stage.act(Gdx.graphics.deltaTime)
        controls.Update(delta)

        for (currentObject in gameObjects)
        {
            currentObject.Update(delta)
        }
    }

    fun Draw()
    {
        // Clearing the screen:
        ScreenUtils.clear(Color.BLACK)

        // UI + Controls:
        stage.draw()

        // Batch:
        batch.begin()
        player.Draw(batch)
        batch.end()
    }

    override fun render(delta: Float)
    {
        Logic(delta)
        Draw()
    }

    override fun resize(width: Int, height: Int)
    {
        stage.viewport.update(width,height, true)
    }

    override fun dispose()
    {
        //TODO: dispose of controls and game objects and player
        Gdx.input.inputProcessor = null
        stage.dispose()
        batch.dispose()
    }

    override fun pause()
    {

    }

    override fun resume()
    {
    }

    override fun hide()
    {

    }
}
