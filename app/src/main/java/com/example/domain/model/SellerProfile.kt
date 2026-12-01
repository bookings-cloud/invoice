package com.example.domain.model

data class SellerProfile(
  val companyName: String = DEFAULT_COMPANY_NAME,
  val address: String = DEFAULT_ADDRESS,
  val trn: String = DEFAULT_TRN,
  val email: String = DEFAULT_EMAIL,
) {
  companion object {
    const val DEFAULT_COMPANY_NAME = "Khwaish General Trading L.L.C -2023"
    const val DEFAULT_ADDRESS =
      "Shop No.9, Textiles Building, Gwadri Market, Al Sabakha Road, Deira, Emirate: Dubai"
    const val DEFAULT_TRN = "100320858200003"
    const val DEFAULT_EMAIL = "khwaishtrdg@gmail.com"
    const val DEFAULT_NEXT_INVOICE_NO = 48902041L
  }
}
