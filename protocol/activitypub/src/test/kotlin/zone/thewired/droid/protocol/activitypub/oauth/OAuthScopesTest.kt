package zone.thewired.droid.protocol.activitypub.oauth

import zone.thewired.droid.core.protocol.signin.AdminAccess
import zone.thewired.droid.core.protocol.signin.SignInAccess
import kotlin.test.Test
import kotlin.test.assertEquals

class OAuthScopesTest {
    private fun afterAdminSignIn(granted: String?): AdminAccess =
        OAuthScopes.adminAccess(OAuthScopes.ADMIN_SCOPES, granted)

    @Test
    fun `each access asks for its own scopes`() {
        assertEquals("read write follow push", OAuthScopes.requestedFor(SignInAccess.Standard))
        assertEquals("read write follow push admin:read admin:write", OAuthScopes.requestedFor(SignInAccess.Admin))
    }

    @Test
    fun `a pending sign-in without stored scopes asked for the standard ones`() {
        assertEquals(OAuthScopes.STANDARD_SCOPES, OAuthScopes.requestedIn(null))
        assertEquals(OAuthScopes.ADMIN_SCOPES, OAuthScopes.requestedIn(OAuthScopes.ADMIN_SCOPES))
    }

    @Test
    fun `an admin sign-in is granted both admin scopes or the whole admin scope`() {
        assertEquals(AdminAccess.Granted, afterAdminSignIn("read write follow push admin:read admin:write"))
        assertEquals(AdminAccess.Granted, afterAdminSignIn("read write admin"))
    }

    @Test
    fun `an admin sign-in missing an admin scope is not granted`() {
        assertEquals(AdminAccess.NotGranted, afterAdminSignIn("read write follow push"))
        assertEquals(AdminAccess.NotGranted, afterAdminSignIn("read write admin:read"))
        assertEquals(AdminAccess.NotGranted, afterAdminSignIn("read write admin:write"))
    }

    @Test
    fun `an admin sign-in the server says nothing about is unknown`() {
        assertEquals(AdminAccess.Unknown, afterAdminSignIn(null))
    }

    @Test
    fun `a standard sign-in is never granted`() {
        assertEquals(AdminAccess.NotGranted, OAuthScopes.adminAccess(OAuthScopes.STANDARD_SCOPES, "admin"))
        assertEquals(AdminAccess.NotGranted, OAuthScopes.adminAccess(OAuthScopes.STANDARD_SCOPES, null))
    }
}
