package ba.sum.fsre.mojkalkulator

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import ba.sum.fsre.mojkalkulator.databinding.ActivityMainBinding
import java.math.BigDecimal
import java.math.RoundingMode

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // Trenutni unos koji se prikazuje
    private var currentInput = "0"
    
    // Spremljeni prvi operand
    private var storedOperand: BigDecimal? = null
    
    // Odabrani operator (+, -, *, /)
    private var pendingOperator: Operator? = null
    
    // Je li upravo prikazan rezultat
    private var isResultShown = false
    
    // Prikaz izraza (za gornji TextView)
    private var expressionText = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupDigitButtons()
        setupOperatorButtons()
        setupActionButtons()
        
        updateDisplay()
    }

    /**
     * Postavljanje listenera za brojčane tipke (0-9) i decimalni zarez
     */
    private fun setupDigitButtons() = with(binding) {
        val digitButtons = mapOf(
            btnZero to "0",
            btnOne to "1",
            btnTwo to "2",
            btnThree to "3",
            btnFour to "4",
            btnFive to "5",
            btnSix to "6",
            btnSeven to "7",
            btnEight to "8",
            btnNine to "9"
        )
        
        digitButtons.forEach { (button, digit) ->
            button.setOnClickListener { appendDigit(digit) }
        }
        
        btnDot.setOnClickListener { appendDecimalPoint() }
    }

    /**
     * Postavljanje listenera za operatore (+, -, *, /)
     */
    private fun setupOperatorButtons() = with(binding) {
        btnPlus.setOnClickListener { selectOperator(Operator.ADD) }
        btnMinus.setOnClickListener { selectOperator(Operator.SUBTRACT) }
        btnMultiply.setOnClickListener { selectOperator(Operator.MULTIPLY) }
        btnDivide.setOnClickListener { selectOperator(Operator.DIVIDE) }
    }

    /**
     * Postavljanje listenera za akcijske tipke (AC, DEL, =)
     */
    private fun setupActionButtons() = with(binding) {
        btnAc.setOnClickListener { clearAll() }
        btnDel.setOnClickListener { deleteLastDigit() }
        btnEquals.setOnClickListener { calculateResult() }
    }

    /**
     * Dodavanje znamenke na trenutni unos
     */
    private fun appendDigit(digit: String) {
        // Ako je upravo prikazan rezultat, započni novi unos
        if (isResultShown) {
            currentInput = "0"
            expressionText = ""
            isResultShown = false
        }
        
        // Ako je trenutni prikaz "0", zamijeni ga s novom znamenkom (osim ako je "0")
        currentInput = if (currentInput == "0" && digit != "0") {
            digit
        } else if (currentInput == "0" && digit == "0") {
            "0"
        } else {
            currentInput + digit
        }
        
        updateDisplay()
    }

    /**
     * Dodavanje decimalnog zareza
     */
    private fun appendDecimalPoint() {
        if (isResultShown) {
            currentInput = "0."
            expressionText = ""
            isResultShown = false
        } else if (!currentInput.contains(".")) {
            currentInput += "."
        }
        updateDisplay()
    }

    /**
     * Odabir aritmetičkog operatora
     */
    private fun selectOperator(operator: Operator) {
        val value = currentInput.toBigDecimalOrNull() ?: return
        
        // Ako već imamo operator i nismo upravo prikazali rezultat, izračunaj međurezultat
        if (pendingOperator != null && !isResultShown) {
            val result = calculateOperation(storedOperand!!, value, pendingOperator!!)
            if (result == null) {
                showError()
                return
            }
            storedOperand = result
            expressionText = formatNumber(result) + " " + operator.symbol
        } else {
            storedOperand = value
            expressionText = formatNumber(value) + " " + operator.symbol
        }
        
        pendingOperator = operator
        currentInput = "0"
        isResultShown = false
        
        updateDisplay()
    }

    /**
     * Izračunavanje rezultata
     */
    private fun calculateResult() {
        val secondOperand = currentInput.toBigDecimalOrNull() ?: return
        val firstOperand = storedOperand ?: return
        val operator = pendingOperator ?: return
        
        val result = calculateOperation(firstOperand, secondOperand, operator)
        
        if (result == null) {
            showError()
            return
        }
        
        // Prikaz kompletnog izraza
        expressionText = formatNumber(firstOperand) + " " + operator.symbol + " " + formatNumber(secondOperand) + " ="
        currentInput = formatNumber(result)
        storedOperand = result
        pendingOperator = null
        isResultShown = true
        
        updateDisplay()
    }

    /**
     * Izvršavanje aritmetičke operacije
     */
    private fun calculateOperation(a: BigDecimal, b: BigDecimal, operator: Operator): BigDecimal? {
        return try {
            when (operator) {
                Operator.ADD -> a + b
                Operator.SUBTRACT -> a - b
                Operator.MULTIPLY -> a * b
                Operator.DIVIDE -> {
                    if (b.compareTo(BigDecimal.ZERO) == 0) {
                        null // Dijeljenje s nulom
                    } else {
                        a.divide(b, 10, RoundingMode.HALF_UP).stripTrailingZeros()
                    }
                }
            }
        } catch (e: ArithmeticException) {
            null
        }
    }

    /**
     * Brisanje svega (AC)
     */
    private fun clearAll() {
        currentInput = "0"
        storedOperand = null
        pendingOperator = null
        expressionText = ""
        isResultShown = false
        updateDisplay()
    }

    /**
     * Brisanje zadnje znamenke (DEL)
     */
    private fun deleteLastDigit() {
        if (isResultShown) {
            // Nakon prikaza rezultata, DEL briše sve
            clearAll()
            return
        }
        
        currentInput = if (currentInput.length > 1) {
            currentInput.dropLast(1)
        } else {
            "0"
        }
        
        // Ako ostane samo minus, vrati na 0
        if (currentInput == "-") {
            currentInput = "0"
        }
        
        updateDisplay()
    }

    /**
     * Prikaz greške (npr. dijeljenje s nulom)
     */
    private fun showError() {
        currentInput = "Error"
        storedOperand = null
        pendingOperator = null
        isResultShown = true
        updateDisplay()
    }

    /**
     * Ažuriranje prikaza na ekranu
     */
    private fun updateDisplay() {
        binding.tvDisplay.text = currentInput
        binding.tvExpression.text = expressionText
    }

    /**
     * Formatiranje broja za prikaz (uklanja nepotrebne decimalne nule)
     */
    private fun formatNumber(number: BigDecimal): String {
        return number.stripTrailingZeros().toPlainString()
    }

    /**
     * Enumeracija operatora
     */
    enum class Operator(val symbol: String) {
        ADD("+"),
        SUBTRACT("-"),
        MULTIPLY("×"),
        DIVIDE("÷")
    }
}
