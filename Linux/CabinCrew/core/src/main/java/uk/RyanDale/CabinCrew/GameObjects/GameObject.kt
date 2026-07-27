package uk.RyanDale.CabinCrew.GameObjects

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.utils.Disposable

abstract class GameObject : Disposable
{
    // Member Data:
    protected lateinit var texture: Texture
    protected var x = 300f
    protected var y = 300f

    // Member Functions:
    open fun Update(aDelta : Float) {}
    open fun Draw(aSpriteBatch: SpriteBatch) { aSpriteBatch.draw(texture,x,y) }
    override fun dispose() { texture.dispose() }
}
