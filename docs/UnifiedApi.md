# UnifiedApi

All URIs are relative to *https://apitest.cybersource.com*

Method | HTTP request | Description
------------- | ------------- | -------------
[**autofillTransaction**](UnifiedApi.md#autofillTransaction) | **POST** /icc/v1/autofill | Autofill transaction
[**credentialsForInstruction**](UnifiedApi.md#credentialsForInstruction) | **POST** /icc/v1/credentials-for-instruction | Credentials for instruction


<a name="autofillTransaction"></a>
# **autofillTransaction**
> AutofillCredentialsResponse200 autofillTransaction(autofillCredentialsRequest)

Autofill transaction

Execute an autofill transaction that combines purchase-intent creation and payment-credential retrieval for an already-enrolled consumer. Use this endpoint instead of chaining Initiate a purchase intent and Retrieve payment credentials when the consumer&#39;s card is already enrolled — identify the consumer via buyerInformation.merchantCustomerId, or optionally pass consumer for inline enrollment if the referenced token is not yet enrolled. Provide a payment reference (paymentInformation), device information, assurance data, and transaction data for the merchant/order. Always returns COMPLETED (HTTP 200) with a signed payload; unlike the other Intelligent Commerce operations, this endpoint does not have a PENDING/202 branch.

### Example
```java
// Import classes:
//import Invokers.ApiException;
//import Api.UnifiedApi;


UnifiedApi apiInstance = new UnifiedApi();
AutofillCredentialsRequest autofillCredentialsRequest = new AutofillCredentialsRequest(); // AutofillCredentialsRequest | 
try {
    AutofillCredentialsResponse200 result = apiInstance.autofillTransaction(autofillCredentialsRequest);
    System.out.println(result);
} catch (ApiException e) {
    System.err.println("Exception when calling UnifiedApi#autofillTransaction");
    e.printStackTrace();
}
```

### Parameters

Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **autofillCredentialsRequest** | [**AutofillCredentialsRequest**](AutofillCredentialsRequest.md)|  |

### Return type

[**AutofillCredentialsResponse200**](AutofillCredentialsResponse200.md)

### Authorization

No authorization required

### HTTP request headers

 - **Content-Type**: application/json;charset=utf-8
 - **Accept**: application/hal+json;charset=utf-8

<a name="credentialsForInstruction"></a>
# **credentialsForInstruction**
> CredentialsForInstructionResponse200 credentialsForInstruction(agenticCredentialsForInstructionRequest)

Credentials for instruction

Execute a single call that enrolls the consumer and card if needed, creates a purchase intent, and returns payment credentials. Always returns HTTP 200 with status COMPLETED on success; there is no PENDING/202 branch for this endpoint. The instructionId returned is used for Cancel a purchase intent, Retrieve payment credentials, and Confirm transaction events, which each note the rules that apply specifically to purchase intents created with Credentials for instruction. Exactly one transactionData entry and exactly one mandateReferenceData entry are accepted. paymentInformation.transientToken is not accepted on this endpoint.

### Example
```java
// Import classes:
//import Invokers.ApiException;
//import Api.UnifiedApi;


UnifiedApi apiInstance = new UnifiedApi();
AgenticCredentialsForInstructionRequest agenticCredentialsForInstructionRequest = new AgenticCredentialsForInstructionRequest(); // AgenticCredentialsForInstructionRequest | 
try {
    CredentialsForInstructionResponse200 result = apiInstance.credentialsForInstruction(agenticCredentialsForInstructionRequest);
    System.out.println(result);
} catch (ApiException e) {
    System.err.println("Exception when calling UnifiedApi#credentialsForInstruction");
    e.printStackTrace();
}
```

### Parameters

Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **agenticCredentialsForInstructionRequest** | [**AgenticCredentialsForInstructionRequest**](AgenticCredentialsForInstructionRequest.md)|  |

### Return type

[**CredentialsForInstructionResponse200**](CredentialsForInstructionResponse200.md)

### Authorization

No authorization required

### HTTP request headers

 - **Content-Type**: application/json;charset=utf-8
 - **Accept**: application/hal+json;charset=utf-8

