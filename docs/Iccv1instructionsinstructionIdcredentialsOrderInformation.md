
# Iccv1instructionsinstructionIdcredentialsOrderInformation

## Properties
Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**amountDetail** | [**IccAmountDetail**](IccAmountDetail.md) |  | 
**shipTo** | [**Iccv1instructionsinstructionIdcredentialsOrderInformationShipTo**](Iccv1instructionsinstructionIdcredentialsOrderInformationShipTo.md) |  |  [optional]
**lineItems** | [**List&lt;Iccv1instructionsinstructionIdcredentialsTransactionDataOrderInformationLineItems&gt;**](Iccv1instructionsinstructionIdcredentialsTransactionDataOrderInformationLineItems.md) | (Optional) Ignored for purchase intents created with Credentials for instruction. |  [optional]
**deliveryMethod** | **String** | (Conditional) An indication of the manner in which the purchased goods are to be delivered   Possible values:     - &#x60;NO_DELIVERY&#x60;   - &#x60;ADDRESS_BILLING&#x60;   - &#x60;ADDRESS_ON_FILE&#x60;   - &#x60;ADDRESS_OTHER&#x60;   - &#x60;PICKUP&#x60;   - &#x60;ELECTRONIC&#x60;  |  [optional]



