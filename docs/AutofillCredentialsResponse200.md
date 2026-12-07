
# AutofillCredentialsResponse200

## Properties
Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**clientCorrelationId** | **String** | Client Correlation Id used during the tokenization or during FIDO assertion. | 
**instructionId** | **String** | Transaction identifier. |  [optional]
**status** | **String** | Status of the request. Always &#x60;COMPLETED&#x60; for the Autofill endpoint. Possible values:   - &#x60;COMPLETED&#x60;  |  [optional]
**signedPayload** | **String** | Signed payload containing the payment credentials. |  [optional]



