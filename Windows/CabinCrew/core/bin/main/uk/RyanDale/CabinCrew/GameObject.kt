package uk.RyanDale.CabinCrew

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch

// TODO: add disposable interface
open class GameObject
{
    // Member Data:
    protected lateinit var texture: Texture
    protected var x = 100f
    protected var y = 100f

    // Initialization Block:
    init
    {
        // Visuals:
        texture = Texture("Player.png")

        // Position:
        x = Gdx.graphics.width / 2f - texture.width / 2
        y = Gdx.graphics.height / 2f - texture.height / 2
    }

    // Member Functions:
    open fun Update(aDelta : Float)
    {

    }

    fun Draw(aSpriteBatch: SpriteBatch)
    {
        aSpriteBatch.draw(texture,x,y)
    }
}
