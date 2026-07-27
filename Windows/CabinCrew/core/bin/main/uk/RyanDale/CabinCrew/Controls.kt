package uk.RyanDale.CabinCrew

// Imports:
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.scenes.scene2d.ui.Touchpad

// Handles all the inputs and controller inputs for the game
// TODO: add disposable interface
class Controls(private val stage: Stage)
{
    // Member Data:
    private var recievers : MutableList<InputReceiver> = mutableListOf() // empty receiver list
    private var inputs : InputData = InputData()
    public lateinit var touchpad: Touchpad

    // Initialization Block:
    init
    {
        // TouchPad:
        val touchpadSkin = Skin()
        touchpadSkin.add("TouchBackground", Texture("DPad.png"))
        touchpadSkin.add("TouchKnob", Texture("Knob.png"))
        val touchpadStyle = Touchpad.TouchpadStyle()

        val touchpadBackground = touchpadSkin.getDrawable("TouchBackground")
        val touchpadKnob = touchpadSkin.getDrawable("TouchKnob")
        touchpadStyle.background = touchpadBackground
        touchpadStyle.knob = touchpadKnob

        touchpad = Touchpad(10f, touchpadStyle)
        touchpad.x = 40f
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
        recievers.removeIf { it == null } // (Removes nulls from list)
        for (currentReceiver in recievers)
        {
            val newInputs = currentReceiver.UpdateInput(inputs)
            inputs = newInputs
        }
    }

    // Adding and removing Receivers:

    fun AddInputReceiver(aInputReceiver: InputReceiver)
    {
        recievers.add(aInputReceiver)
    }
    fun RemoveInputReceiver(aInputReceiver: InputReceiver)
    {
        recievers.remove(aInputReceiver)
    }

}


