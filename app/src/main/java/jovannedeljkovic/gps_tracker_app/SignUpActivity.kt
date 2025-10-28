package jovannedeljkovic.gps_tracker_app

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class SignUpActivity : AppCompatActivity() {

    private lateinit var etNewEmail: EditText
    private lateinit var etNewPassword: EditText
    private lateinit var btnCreateAccount: Button
    private lateinit var tvBackToLogin: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup)

        etNewEmail = findViewById(R.id.etNewEmail)
        etNewPassword = findViewById(R.id.etNewPassword)
        btnCreateAccount = findViewById(R.id.btnCreateAccount)
        tvBackToLogin = findViewById(R.id.tvBackToLogin)

        btnCreateAccount.setOnClickListener {
            val email = etNewEmail.text.toString().trim()
            val password = etNewPassword.text.toString().trim()

            val prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE)
            val existingEmail = prefs.getString("saved_email", null)

            if (email.isBlank() || password.length < 4) {
                Toast.makeText(this, "Unesite validan email i lozinku (min 4 karaktera)", Toast.LENGTH_SHORT).show()
            } else if (email == existingEmail) {
                Toast.makeText(this, "Korisnik već postoji", Toast.LENGTH_SHORT).show()
            } else {
                prefs.edit()
                    .putString("saved_email", email)
                    .putString("saved_password", password)
                    .apply()

                Toast.makeText(this, "Nalog kreiran", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        }

        tvBackToLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}