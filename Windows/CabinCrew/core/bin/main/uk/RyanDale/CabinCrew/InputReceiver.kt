package uk.RyanDale.CabinCrew

data class InputData
(
    var knobPercentX: Float = 0.0f,
    var knobPercentY: Float = 0.0f,
    var knobHeldDown: Boolean = false,
    var inputA: Boolean = false,
    var inputB: Boolean = false
)

interface InputReceiver
{
    fun UpdateInput(inputsReceived : InputData) : InputData
}
