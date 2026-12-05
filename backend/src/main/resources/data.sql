INSERT INTO problems VALUES
 (1,'Sum of Two Numbers','Read two integers and print their sum.','Easy',2000,256),
 (2,'Reverse a String','Read one line and print it reversed.','Easy',2000,256),
 (3,'Maximum Subarray','The first number is n, followed by n integers. Print the largest sum of a non-empty contiguous subarray.','Medium',2000,256)
ON CONFLICT DO NOTHING;
INSERT INTO test_cases VALUES
 (1,1,'2 3','5',true), (2,1,'-10 4','-6',false), (3,1,'1000000 2000000','3000000',false),
 (4,2,'hello','olleh',true), (5,2,'ab cd','dc ba',false),
 (6,3,E'9\n-2 1 -3 4 -1 2 1 -5 4','6',true), (7,3,E'3\n-5 -2 -9','-2',false)
ON CONFLICT DO NOTHING;
