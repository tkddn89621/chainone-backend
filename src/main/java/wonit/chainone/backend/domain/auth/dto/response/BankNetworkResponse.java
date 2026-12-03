package wonit.chainone.backend.domain.auth.dto.response;

public record BankNetworkResponse(
        boolean allowed,
        String networkName,
        String ip
) {
}
