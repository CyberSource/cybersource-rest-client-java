
# Iccv1instructionsinstructionIdcredentialsTransactionData

## Properties
Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**clientReferenceInformation** | [**Iccv1instructionsinstructionIdcredentialsClientReferenceInformation**](Iccv1instructionsinstructionIdcredentialsClientReferenceInformation.md) |  | 
**mandateReferenceData** | [**List&lt;Iccv1instructionsinstructionIdcredentialsMandateReferenceData&gt;**](Iccv1instructionsinstructionIdcredentialsMandateReferenceData.md) | (Conditional) Mandate Reference Data.   Required with exactly one entry for purchase intents created with Credentials for instruction; optional for other purchase intents.  |  [optional]
**type** | **String** | (Conditional) Type of the transaction. This field is used to determine the type of transaction and the associated processing rules.   Possible values:     - &#x60;PURCHASE&#x60; (Default)   - &#x60;BILL_PAYMENT&#x60;   - &#x60;MONEY_TRANSFER&#x60;   - &#x60;DISBURSEMENT&#x60;   - &#x60;P2P&#x60;    Ignored for purchase intents created with Credentials for instruction.  |  [optional]
**orderInformation** | [**Iccv1instructionsinstructionIdcredentialsOrderInformation**](Iccv1instructionsinstructionIdcredentialsOrderInformation.md) |  | 
**paymentServiceProviderUrl** | **String** | (Conditional) URL of the payment service provider. Ignored for purchase intents created with Credentials for instruction. |  [optional]
**paymentServiceProviderName** | **String** | (Conditional) Name of the payment service provider. Ignored for purchase intents created with Credentials for instruction. |  [optional]
**merchantOrderId** | **String** | (Conditional) Digital Payment Application generated order/invoice number corresponding to a Consumer purchase. Ignored for purchase intents created with Credentials for instruction. |  [optional]
**merchantInformation** | [**Iccv1instructionsinstructionIdcredentialsMerchantInformation**](Iccv1instructionsinstructionIdcredentialsMerchantInformation.md) |  | 
**paymentOptions** | [**Iccv1instructionsinstructionIdcredentialsPaymentOptions**](Iccv1instructionsinstructionIdcredentialsPaymentOptions.md) |  |  [optional]
**attachments** | [**List&lt;Iccv1instructionsinstructionIdcredentialsAttachments&gt;**](Iccv1instructionsinstructionIdcredentialsAttachments.md) | (Optional) Ignored for purchase intents created with Credentials for instruction. |  [optional]



