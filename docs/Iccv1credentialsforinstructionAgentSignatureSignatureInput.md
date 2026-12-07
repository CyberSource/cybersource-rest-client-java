
# Iccv1credentialsforinstructionAgentSignatureSignatureInput

## Properties
Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**created** | **String** | (Required) UTC Unix epoch seconds when the signature was generated. | 
**keyId** | **String** | (Required) Identity of the public key used to verify the signature. | 
**alg** | **String** | (Required) Algorithm used to generate or verify the signature.   Possible values:   - &#x60;Ed25519&#x60;   - &#x60;RS256&#x60;   - &#x60;ES256&#x60;  | 
**expires** | **String** | (Required) UTC Unix epoch seconds after which the signature is no longer valid. | 
**nonce** | **String** | (Required) A value unique per request, used to prevent replay. | 
**tag** | **String** | (Required) Signature purpose. Use the value documented on the operation you are calling.   Possible values:   - &#x60;credential-request&#x60;   - &#x60;confirmation-request&#x60;   - &#x60;cancel-request&#x60;  | 



