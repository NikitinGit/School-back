package org.example.schoolback.dto.request;

import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class PresentUpdateRequest {
    private String name;

    @Min(value = 0, message = "Цена подарка не может быть отрицательной")
    private Long priceCoins;

    @Min(value = 0, message = "Количество подарков в наличии не может быть отрицательным")
    private Integer stock;
}