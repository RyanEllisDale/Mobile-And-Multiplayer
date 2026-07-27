package uk.RyanDale.CabinCrew.Inputs

import com.badlogic.gdx.utils.Disposable

data class InputData
(
    var knobPercentX: Float = 0.0f,
    var knobPercentY: Float = 0.0f,
    var knobHeldDown: Boolean = false,
    var inputA: Boolean = false,
    var inputB: Boolean = false
)

interface InputReceiver : Disposable
{
    fun UpdateInput(inputsReceived : InputData) : InputData
}
