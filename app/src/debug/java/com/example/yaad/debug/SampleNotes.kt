package com.example.yaad.debug

data class SampleNote(val title: String, val text: String)

val sampleNotes = listOf(
//    SampleNote("Light bill", "MSEDCL electricity bill 1847 rupees. Last date 29 Dec. Pay by UPI. Consumer number 160230458812."),
    SampleNote("Dentist", "Dr. Kulkarni dentist appointment Friday 19 Dec at 5:30 PM, Gangapur Road. Take the old X-ray."),
    SampleNote("Doodh aur ande", "Ghar jaate time doodh aur ande lene hain. Paneer bhi lena, 250 gram."),
    SampleNote("Mummy ki dawai", "Mummy ki dawai khatam ho rahi hai. Medical se lani hai, Sunday se pehle."),
    SampleNote("गॅस सिलेंडर", "गॅस एजन्सीला फोन करून सिलेंडर बुक करायचा आहे. सोमवार संध्याकाळपर्यंत."),
    SampleNote("रियाची पार्टी", "रियाच्या वाढदिवसाची पार्टी शनिवारी संध्याकाळी 6 वाजता आहे. भेट म्हणून पुस्तक घ्यायचे."),
    SampleNote("Train to Mumbai", "Panchavati Express 12110, Nashik to Mumbai, 8 Jan, seat B2 34. Reach station 20 minutes early."),
    SampleNote("Bike service", "Bike service due, 6000 km done. Honda service centre on College Road. Book a slot for Saturday."),
    SampleNote("बँकेचे काम", "सोमवार को बैंक जाना है और FD के कागज़ जमा करने हैं। आधार की कॉपी साथ रखनी है।"),
    SampleNote("Riya gift", "Riya ko laptop bag gift dena hai. Uska birthday 28 Dec ko hai. Budget 1500 rupaye."),
    SampleNote("काकांचे पैसे", "शेजारच्या काकांना ट्रिपचे पैसे द्यायचे आहेत, 2500 रुपये, रविवारी."),
    SampleNote("Library book", "Return the library book Atomic Habits by 24 Dec. Late fee is 5 rupees per day."),
    SampleNote("Goa weekend trip", "Goa trip 9 to 11 January with Aman and Riya. Leaving Nashik on Friday 9 Jan at 6 AM by car, lunch stop at Kolhapur. Hotel: Sea Breeze Resort, Calangute, booking ID SB48213, two rooms, 3200 rupees per night each. Check-in is after 2 PM, check-out is 11 AM. Breakfast is included but dinner is not. On Saturday we want to see the Dudhsagar waterfall in the morning, the jeep ticket is 800 per person and must be booked a day before. Carry sunscreen, one power bank and ID proof. Riya will pay for the petrol and Aman will pay for the jeep tickets. Return on Sunday 11 Jan, leave Goa by 1 PM to reach Nashik before midnight. Do not forget to return the rented scooter to Mr. Fernandes by 10 AM on Sunday, deposit is 2000 rupees."),
    SampleNote("Ghar ki marammat", "Ghar ki marammat ki list, January me karni hai. Sabse pehle kitchen ka nal leak ho raha hai, Sandeep plumber Tuesday subah aayega. Bathroom ki light kharab hai, electrician Pawar ko bolna hai, woh Thursday ke baad free hai. Hall ki deewar par seelan aayi hai, painter ka estimate 14000 rupaye aaya hai, lekin hum 11000 me baat karenge. Terrace ki tanki ka dhakkan toota hai, naya dhakkan lagbhag 600 rupaye ka hoga, hardware dukaan se lena. Almari ka tala bhi badalna hai. Sabka kharcha milake 20000 se upar nahi jana chahiye. Payment cash me nahi, UPI se karna aur bill rakhna."),
    SampleNote("चुलत भावाचं लग्न", "चुलत भावाच्या लग्नाची तयारी. लग्न 21 फेब्रुवारीला पुण्यात, शुभमंगल कार्यालय, कोथरूड येथे आहे. मुहूर्त दुपारी 12 वाजून 10 मिनिटांनी. आम्ही 20 तारखेला रात्रीच्या बसने निघणार आहोत. बसचे तिकीट बुक करायचे आहे, तीन सीट लागतील. भेट म्हणून चांदीचे नाणे घ्यायचे आहे, बजेट 3000 रुपये. आईसाठी नवीन साडी घ्यायची आहे, ती रविवारी बाजारात जाऊन पाहायची. बाबांना कुर्ता शिवायला टाकायचा आहे, शिंपी काका आठ दिवस घेतात, म्हणून आजच द्यायला हवा. हॉटेल बुक करायची गरज नाही, काकांकडे राहण्याची सोय आहे."),
    SampleNote("Login crash meeting", "Meeting with Aman about the login crash, Tuesday 10 AM. The crash happens only on Android 14 phones when the screen is rotated while the camera is open. Root cause is that the photo loader keeps a reference to the old activity. Fix: load the photo in the ViewModel and release it when the screen closes. Aman will make the fix by Monday 22 December. Riya will test on two phones, a Pixel and a Samsung. We also agreed to remove the old analytics library because it adds 4 MB to the app. The release candidate goes to the testers on Thursday. If the crash is still there on Thursday, we delay the release by one week and tell the client on Friday. Next meeting is on 29 December at 3 PM, Aman will bring the crash numbers from Play Console.")
)
