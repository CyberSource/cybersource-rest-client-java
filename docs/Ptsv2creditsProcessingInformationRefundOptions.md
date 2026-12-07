
# Ptsv2creditsProcessingInformationRefundOptions

## Properties
Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**reason** | **String** | Must be set to &#x60;pow&#x60; for Mastercard Gaming Payment of Winnings tranactions. |  [optional]
**reconciliationIdAlternate** | **String** | Alternative reference number that can be up to 12 characters in length. If this field is used, it overrides any data added to the ccCaptureService_reconciliationID field. You can use this value to reconcile Cybersource reports with processor reports. |  [optional]
**skipFastRefund** | **Boolean** | Indicates whether to skip fast refund processing for this credit request.  Applicable to follow-on refunds for merchants in India that use VPC processors.  Possible values: - &#x60;true&#x60;: Process the refund as a standard batch file refund. - &#x60;false&#x60;: Process the refund as a fast refund.  |  [optional]



