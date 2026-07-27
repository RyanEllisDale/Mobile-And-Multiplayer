package uk.RyanDale.CabinCrew.GameScreens

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Screen
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.utils.ScreenUtils
import uk.RyanDale.CabinCrew.ClientSide.Client
import uk.RyanDale.CabinCrew.ClientSide.ClientReceiver
import uk.RyanDale.CabinCrew.Graphics
import uk.RyanDale.CabinCrew.Main

abstract class GameScreen(val name : String, val main : Main) : Screen, ClientReceiver
{
    private var actors = mutableListOf<Actor>()

    // Initialization Block:
    // Adds Screen to Client
    protected open fun Logic(delta: Float) {}
    protected open fun Draw() {}

    init
    {
        Client.AddReceiver(name, this)
    }

    protected fun AddActorToStage(actor : Actor)
    {
        actors.add(actor)
        Graphics.stage.addActor(actors.last())
    }

    protected fun ReplaceScreen(makeScreen: (Main) -> GameScreen)
    {
       Gdx.app.postRunnable{
            main.screen.dispose()
            val newScreen = makeScreen(main)
            main.setScreen(newScreen)
       }
    }

    override fun render(delta: Float)
    {
        Client.PollQueue()
        ScreenUtils.clear(Color.BLACK);
        Graphics.viewport.apply();
        Graphics.stage.act(delta)
        Graphics.batch.begin()
        Logic(delta)
        Draw()
        Graphics.batch.end()
        Graphics.stage.draw()
    }

    override fun dispose()
    {
        Client.RemoveReceiver(name)
        for (actor in actors)
        {
            actor.remove()
        }
    }

    override fun resize(width: Int, height: Int)
    {
        Graphics.viewport.update(width, height, true);
        Graphics.batch.setProjectionMatrix(Graphics.viewport.camera.combined);
    }

    override fun show() {}
    override fun pause() {}
    override fun resume() {}
    override fun hide() {}
}
