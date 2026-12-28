package br.com.fiocodex.app.data

sealed class ApiException(
    override val message: String,
    val httpCode: Int? = null,
    override val cause: Throwable? = null
) : Exception(message, cause) {

    class Unauthorized(detail: String) :
        ApiException(detail.ifBlank { "Sessão expirada ou revogada. Faça um novo pareamento." }, 401)

    class Forbidden(detail: String) :
        ApiException(detail.ifBlank { "Operação proibida pelo servidor." }, 403)

    class Conflict(detail: String) :
        ApiException(detail.ifBlank { "A versão mudou no servidor. Recarregando o estado atual." }, 409)

    class ValidationError(detail: String) :
        ApiException(detail.ifBlank { "Dados inválidos enviados ao servidor." }, 422)

    class RateLimited(detail: String) :
        ApiException(detail.ifBlank { "Excesso de tentativas. Aguarde antes de tentar novamente." }, 429)

    class ServerFailure(code: Int, detail: String) :
        ApiException(detail.ifBlank { "Erro no servidor (HTTP $code)." }, code)

    class NetworkFailure(detail: String, cause: Throwable? = null) :
        ApiException(detail.ifBlank { "Sem conexão com o servidor." }, null, cause)

    class UncertainOutcome(detail: String, cause: Throwable? = null) :
        ApiException(
            detail.ifBlank {
                "Conexão perdida após o envio. Consulte o estado real no servidor antes de tentar novamente."
            },
            null,
            cause
        )
}
