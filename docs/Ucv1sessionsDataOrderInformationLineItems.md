
# Ucv1sessionsDataOrderInformationLineItems

## Properties
Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**productCode** | **String** | Code identifying the product. |  [optional]
**productName** | **String** | Name of the product. |  [optional]
**productSku** | **String** | Stock Keeping Unit identifier |  [optional]
**quantity** | **Integer** | Quantity of the product |  [optional]
**unitPrice** | **String** | Price per unit |  [optional]
**unitOfMeasure** | **String** | Unit of measure (e.g. EA, KG, LB) |  [optional]
**totalAmount** | **String** | Total amount for the line item |  [optional]
**taxRate** | **String** | The tax rate of an item. Maximum of 2 decimal places. Valid range is 0 or 0.01 to 99.99.  |  [optional]
**shippingCountryCode** | **String** | Country where item will be shipped |  [optional]
**taxAmount** | **String** | Tax amount applied |  [optional]
**taxAppliedAfterDiscount** | **String** | Indicates if tax applied after discount |  [optional]
**taxStatusIndicator** | **String** | Tax status indicator |  [optional]
**taxTypeCode** | **String** | Tax type code |  [optional]
**amountIncludesTax** | **Boolean** | Indicates if amount includes tax |  [optional]
**typeOfSupply** | **String** | Type of supply |  [optional]
**commodityCode** | **String** | Commodity code |  [optional]
**discountAmount** | **String** | Discount amount applied |  [optional]
**discountApplied** | **Boolean** | Indicates if discount applied |  [optional]
**discountRate** | **String** | Discount rate applied |  [optional]
**invoiceNumber** | **String** | Invoice number for the line item |  [optional]
**taxDetails** | [**Upv1capturecontextsDataOrderInformationTaxDetails**](Upv1capturecontextsDataOrderInformationTaxDetails.md) |  |  [optional]
**fulfillmentType** | **String** | Fulfillment type |  [optional]
**weight** | **String** | Weight of the product |  [optional]
**weightIdentifier** | **String** | Weight identifier |  [optional]
**weightUnit** | **String** | Unit of weight of the product |  [optional]
**referenceDataCode** | **String** | Reference data code |  [optional]
**referenceDataNumber** | **String** | Reference data number |  [optional]
**unitTaxAmount** | **String** | Unit tax amount |  [optional]
**productDescription** | **String** | Description of the product |  [optional]
**giftCardCurrency** | **String** | Gift card currency |  [optional]
**shippingDestinationTypes** | **String** | Shipping destination types |  [optional]
**shippingPreference** | **String** | Optional field that specifies how the shipping address is handled during PayPal checkout.  Possible values (case-sensitive): - &#x60;GET_FROM_FILE&#x60;: Uses the shipping address available from the customer&#39;s PayPal account. - &#x60;SET_PROVIDED_ADDRESS&#x60;: Uses the shipping address supplied in the &#x60;shipTo&#x60; object. The customer cannot change this address during PayPal checkout. A &#x60;shipTo&#x60; address must be provided when using this value; otherwise, PayPal will not be presented as an available payment option within Unified Checkout. - &#x60;NO_SHIPPING&#x60;: No shipping address is required. Use this value for transactions such as digital goods or services.  **Default behavior**  If &#x60;shippingPreference&#x60; is omitted: - If &#x60;requestShipping&#x60; &#x3D; &#x60;false&#x60;, Unified Checkout uses &#x60;NO_SHIPPING&#x60;. - If &#x60;requestShipping&#x60; is &#x60;true&#x60; and a &#x60;shipTo&#x60; address is provided, Unified Checkout uses &#x60;SET_PROVIDED_ADDRESS&#x60;. - If &#x60;requestShipping&#x60; is &#x60;true&#x60; and no &#x60;shipTo&#x60; address is provided, Unified Checkout uses &#x60;GET_FROM_FILE&#x60;.  |  [optional]
**gift** | **Boolean** | Indicates if item is a gift |  [optional]
**passenger** | [**Upv1capturecontextsDataOrderInformationPassenger**](Upv1capturecontextsDataOrderInformationPassenger.md) |  |  [optional]



