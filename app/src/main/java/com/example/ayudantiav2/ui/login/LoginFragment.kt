package com.example.ayudantia9nov

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.ayudantiav2.R
import com.example.ayudantiav2.databinding.FragmentLoginBinding
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignInOptions.*
import com.google.android.gms.common.api.ApiException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth


/**
 * Fragmento para manejar la autenticación de usuario (Login) usando Firebase y Google.
 */
class LoginFragment : Fragment() {

    private val TAG = "LoginFragment"

    private var _binding: FragmentLoginBinding? = null
    // Esta propiedad solo es válida entre onCreateView y onDestroyView.
    private val binding get() = _binding!!

    // Inicialización de Firebase Auth
    private lateinit var auth: FirebaseAuth
    // Inicialización de Google Sign-In Client
    private lateinit var googleSignInClient: GoogleSignInClient

    // Launcher para manejar el resultado del intento de inicio de sesión de Google
    private lateinit var googleSignInLauncher: ActivityResultLauncher<Intent>


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Inicializa la instancia de Auth
        auth = Firebase.auth

        // Configura Google Sign-In (GSO) para solicitar el ID y el token ID
        val gso = Builder(DEFAULT_SIGN_IN)
            // IMPORTANTE: Se requiere el token ID para autenticarse con Firebase
            // Reemplaza R.string.default_web_client_id con tu ID de cliente web
            // (este se encuentra en google-services.json)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        // Crea el GoogleSignInClient
        googleSignInClient = GoogleSignIn.getClient(requireActivity(), gso)

        // Inicializa el ActivityResultLauncher para el inicio de sesión de Google
        googleSignInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data: Intent? = result.data
            handleGoogleSignInResult(data)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Verifica si el usuario ya está logueado
        val currentUser = auth.currentUser
        if (currentUser != null) {
            // Si el usuario ya está logueado, navega a la pantalla principal
            // Ejemplo de navegación: findNavController().navigate(R.id.action_loginFragment_to_homeFragment)
            Toast.makeText(context, "Bienvenido de vuelta, ${currentUser.email}", Toast.LENGTH_SHORT).show()
        }

        // Click Listener para Login con Correo/Contraseña
        binding.buttonLogin.setOnClickListener {
            performEmailPasswordLogin()
        }

        // Click Listener para Login con Google (NUEVO)
        binding.buttonGoogleSignIn.setOnClickListener {
            signInWithGoogle()
        }

        // Click Listener para el link de Registro
        binding.textRegisterLink.setOnClickListener {
            // Implementa aquí la navegación al fragmento de Registro
            Toast.makeText(context, "Navegando a Registro...", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Intenta iniciar sesión con el correo y contraseña proporcionados.
     */
    private fun performEmailPasswordLogin() {
        val email = binding.editTextEmail.text.toString()
        val password = binding.editTextPassword.text.toString()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(context, "Por favor, complete Correo y Contraseña.", Toast.LENGTH_SHORT).show()
            return
        }

        // Deshabilita el botón mientras se procesa la solicitud
        binding.buttonLogin.isEnabled = false

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(requireActivity()) { task ->
                if (task.isSuccessful) {
                    // Login exitoso
                    Toast.makeText(context, "¡Login con Correo exitoso! Bienvenido.", Toast.LENGTH_LONG).show()
                    // Navegar
                    // findNavController().navigate(R.id.action_loginFragment_to_homeFragment)
                } else {
                    // Si el login falla
                    Log.w(TAG, "signInWithEmail:failure", task.exception)
                    Toast.makeText(context, "Error en el Login: ${task.exception?.message}",
                        Toast.LENGTH_LONG).show()
                }
                // Habilita el botón de nuevo
                binding.buttonLogin.isEnabled = true
            }
    }

    /**
     * Inicia el flujo de Google Sign-In.
     */
    private fun signInWithGoogle() {
        val signInIntent = googleSignInClient.signInIntent
        googleSignInLauncher.launch(signInIntent)
    }

    /**
     * Procesa el resultado del ActivityResultLauncher de Google Sign-In.
     */
    private fun handleGoogleSignInResult(data: Intent?) {
        try {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            val account = task.getResult(ApiException::class.java)

            Log.d(TAG, "Google sign in exitoso: ID=${account.id}")

            // Utiliza el ID Token para autenticarse con Firebase
            firebaseAuthWithGoogle(account.idToken!!)

        } catch (e: ApiException) {
            // La autenticación de Google falló.
            Log.w(TAG, "Google sign in fallido", e)
            Toast.makeText(context, "Fallo en la autenticación con Google: ${e.statusCode}", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Intercambia las credenciales de Google por una credencial de Firebase.
     */
    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)

        // Opcional: Deshabilitar botones o mostrar progreso
        binding.buttonGoogleSignIn.isEnabled = false
        binding.buttonLogin.isEnabled = false

        auth.signInWithCredential(credential)
            .addOnCompleteListener(requireActivity()) { task ->
                if (task.isSuccessful) {
                    // Login con Firebase y Google exitoso
                    val user = auth.currentUser
                    Toast.makeText(context, "Login con Google/Firebase exitoso. Bienvenido!", Toast.LENGTH_LONG).show()
                    // Navegar
                    findNavController().navigate(R.id.action_nav_login_to_nav_home)

                } else {
                    // Error en la autenticación de Firebase con la credencial de Google
                    Log.w(TAG, "Firebase auth with Google failed", task.exception)
                    Toast.makeText(context, "Fallo en la vinculación Firebase: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
                // Opcional: Habilitar botones o ocultar progreso
                binding.buttonGoogleSignIn.isEnabled = true
                binding.buttonLogin.isEnabled = true
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}