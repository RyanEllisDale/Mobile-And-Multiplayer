package uk.RyanDale.CabinCrew.Inputs

// Imports:
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.scenes.scene2d.ui.Touchpad
import com.badlogic.gdx.utils.Disposable

// Handles all the inputs and controller inputs for the game
class Controls(private val stage: Stage) : Disposable
{
    // Member Data:
    private var receivers : MutableList<InputReceiver> = mutableListOf() // empty receiver list
    private var inputs : InputData = InputData()

    // TouchPad:
    private var touchpadSkin: Skin = Skin()
    public lateinit var touchpad: Touchpad

    // Initialization Block:
    init
    {
        touchpadSkin.add("TouchBackground", Texture("DPad.png"))
        touchpadSkin.add("TouchKnob", Texture("Knob.png"))
        val touchpadStyle = Touchpad.TouchpadStyle()

        val touchpadBackground = touchpadSkin.getDrawable("TouchBackground")
        val touchpadKnob = touchpadSkin.getDrawable("TouchKnob")
        touchpadStyle.background = touchpadBackground
        touchpadStyle.knob = touchpadKnob

        touchpad = Touchpad(10f, touchpadStyle)
        touchpad.x = stage.viewport.worldWidth - 140f
        touchpad.y = 40f
        touchpad.addListener(object : InputListener()
        {
            override fun touchDown(event: InputEvent?, x: Float, y: Float, pointer: Int, button: Int) : Boolean {
                inputs.knobHeldDown = true
                return true;
            }

            override fun touchUp(event: InputEvent?, x: Float, y: Float, pointer: Int, button: Int) {
                inputs.knobHeldDown = false
            }
        })

        // Stage:
        stage.addActor(touchpad)
        Gdx.input.inputProcessor = stage
    }

    // Loops through all the receivers this controller sends to,
    // and sends the current input data to them
    fun Update(aDelta : Float)
    {
        // Updating Inputs Knobs Percent Data:
        inputs.knobPercentX = touchpad.knobPercentX
        inputs.knobPercentY = touchpad.knobPercentY

        // Updating Inputs For All Receivers:
        receivers.removeIf { it == null } // (Removes nulls from list)
        for (currentReceiver in receivers)
        {
            val newInputs = currentReceiver.UpdateInput(inputs)
            inputs = newInputs
        }
    }

    // Adding and removing Receivers:

    fun AddInputReceiver(aInputReceiver: InputReceiver)
    {
        receivers.add(aInputReceiver)
    }
    fun RemoveInputReceiver(aInputReceiver: InputReceiver)
    {
        receivers.remove(aInputReceiver)
    }

    override fun dispose()
    {
        touchpadSkin.dispose()
        for (currentReceiver in receivers)
        {
            currentReceiver.dispose()
        }

    }
}


