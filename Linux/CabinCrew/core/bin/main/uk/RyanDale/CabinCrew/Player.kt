package uk.RyanDale.CabinCrew


class Player : GameObject(), InputReceiver
{
    // Member Data:
    var speed = 10f

    // Member Functions:
    override fun Update(aDelta: Float)
    {

    }

    fun Move(aXScalar : Float, aYScalar : Float)
    {
        // Update Position:
        x = x + (aXScalar * speed)
        y = y + (aYScalar * speed)
    }

    // Interfaces:
    override fun UpdateInput(inputsReceived: InputData): InputData
    {
        if (inputsReceived.knobHeldDown == true)
        {
            Move(inputsReceived.knobPercentX,inputsReceived.knobPercentY)
        }

        return inputsReceived
    }
}
