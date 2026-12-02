package io.miguelsouza.task.shared.validation

import jakarta.validation.Constraint
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import jakarta.validation.Payload
import kotlin.reflect.KClass

@Target(AnnotationTarget.FIELD, AnnotationTarget.VALUE_PARAMETER, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [Utf8MaxBytesValidator::class])
annotation class Utf8MaxBytes(
    val max: Int,
    val message: String = "excede o limite máximo de {max} bytes UTF-8",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = []
)

class Utf8MaxBytesValidator : ConstraintValidator<Utf8MaxBytes, String?> {
    private var maxBytes: Int = 0

    override fun initialize(constraintAnnotation: Utf8MaxBytes) {
        maxBytes = constraintAnnotation.max
    }

    override fun isValid(value: String?, context: ConstraintValidatorContext): Boolean {
        if (value == null) return true
        return value.toByteArray(Charsets.UTF_8).size <= maxBytes
    }
}
